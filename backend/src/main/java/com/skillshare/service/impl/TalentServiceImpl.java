package com.skillshare.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.skillshare.dto.Result;
import com.skillshare.entity.Talent;
import com.skillshare.mapper.TalentMapper;
import com.skillshare.service.ITalentService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.skillshare.utils.CacheClient;
import com.skillshare.utils.RedisData;
import com.skillshare.utils.SystemConstants;
import com.skillshare.utils.TalentRecommendUtil;
import org.springframework.data.geo.Point;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static com.skillshare.utils.RedisConstants.*;

/**
 * <p>
 * 技能达人/导师 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class TalentServiceImpl extends ServiceImpl<TalentMapper, Talent> implements ITalentService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private CacheClient cacheClient;

    @Resource
    private TalentRecommendUtil talentRecommendUtil;

    @Override
    public Result queryById(Long id) {
        // 导师详情属于资料型数据，要求更新后尽快可见，使用普通缓存更合适
        Talent talent = cacheClient.queryWithPassThrough(
                CACHE_TALENT_KEY,
                id,
                Talent.class,
                this::getById,
                CACHE_TALENT_TTL,
                TimeUnit.MINUTES
        );
        if (talent == null) {
            return Result.fail("导师不存在");
        }
        return Result.ok(talent);
    }

    private static final ExecutorService CACHE_REBUILD_EXECUTOR = Executors.newFixedThreadPool(10);

    public void saveTalent2Redis(Long id, Long expireSeconds) {
        // 1.查询导师数据
        Talent talent = getById(id);
        // 2.封装逻辑过期时间
        RedisData redisData = new RedisData();
        redisData.setData(talent);
        redisData.setExpireTime(LocalDateTime.now().plusSeconds(expireSeconds));
        // 3.写入redis
        stringRedisTemplate.opsForValue().set(CACHE_TALENT_KEY + id, JSONUtil.toJsonStr(redisData));
    }

    @Override
    @Transactional
    public Result create(Talent talent) {
        if (talent == null) {
            return Result.fail("请求体不能为空");
        }
        if (talent.getId() != null) {
            return Result.fail("新增导师不应传入id");
        }
        if (talent.getTypeId() == null) {
            return Result.fail("技能分类 typeId 不能为空");
        }
        talent.setCreateTime(LocalDateTime.now());
        talent.setUpdateTime(LocalDateTime.now());
        boolean ok = save(talent);
        if (!ok) {
            return Result.fail("新增导师失败");
        }
        // 写入 GEO（失败则加入 dirty 集合，交给后台补偿）
        trySyncGeoOrMarkDirty(talent.getId(), null, talent.getTypeId(), talent.getX(), talent.getY());
        return Result.ok(talent.getId());
    }

    @Override
    @Transactional
    public Result update(Talent talent) {
        Long id = talent.getId();
        if (id == null) {
            return Result.fail("导师id不能为空");
        }
        Talent old = getById(id);
        if (old == null) {
            return Result.fail("导师不存在");
        }
        // 避免把 typeId 更新成 null
        if (talent.getTypeId() == null) {
            talent.setTypeId(old.getTypeId());
        }
        talent.setUpdateTime(LocalDateTime.now());
        // 1.更新数据库
        updateById(talent);
        // 2.删除缓存
        stringRedisTemplate.delete(CACHE_TALENT_KEY + talent.getId());

        // 3.同步 GEO：分类变化需要从旧 key 移除；坐标变化/清空也需要更新
        trySyncGeoOrMarkDirty(id, old.getTypeId(), talent.getTypeId(), talent.getX(), talent.getY());
        return Result.ok();
    }

    @Override
    public Result queryTalentByType(Integer typeId, Integer current, Double x, Double y) {
        // 1.判断是否需要根据坐标查询
        if (x == null || y == null) {
            // 不需要坐标查询，按数据库查询
            Page<Talent> page = query()
                    .eq("type_id", typeId)
                    .page(new Page<>(current, SystemConstants.DEFAULT_PAGE_SIZE));
            // 返回数据
            return Result.ok(page.getRecords());
        }

        // 2.计算分页参数
        int from = (current - 1) * SystemConstants.DEFAULT_PAGE_SIZE;
        int end = current * SystemConstants.DEFAULT_PAGE_SIZE;

        // 3.查询redis、按照距离排序、分页。结果：talentId、distance
        String key = TALENT_GEO_KEY + typeId;
        GeoResults<RedisGeoCommands.GeoLocation<String>> results = stringRedisTemplate.opsForGeo()
                .search(
                        key,
                        GeoReference.fromCoordinate(x, y),
                        new Distance(5000),
                        RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs().includeDistance().limit(end)
                );
        // 4.解析出id
        if (results == null) {
            return Result.ok(Collections.emptyList());
        }
        List<GeoResult<RedisGeoCommands.GeoLocation<String>>> list = results.getContent();
        if (list.size() <= from) {
            // 没有下一页了，结束
            return Result.ok(Collections.emptyList());
        }
        // 4.1.截取 from ~ end的部分
        List<Long> ids = new ArrayList<>(list.size());
        Map<String, Distance> distanceMap = new HashMap<>(list.size());
        list.stream().skip(from).forEach(result -> {
            // 4.2.获取导师id
            String talentIdStr = result.getContent().getName();
            ids.add(Long.valueOf(talentIdStr));
            // 4.3.获取距离
            Distance distance = result.getDistance();
            distanceMap.put(talentIdStr, distance);
        });
        // 5.根据id查询Talent
        String idStr = StrUtil.join(",", ids);
        List<Talent> talents = query().in("id", ids).last("ORDER BY FIELD(id," + idStr + ")").list();
        for (Talent talent : talents) {
            talent.setDistance(distanceMap.get(talent.getId().toString()).getValue());
        }
        // 6.返回
        return Result.ok(talents);
    }

    @Override
    public Result recommendTalents(Integer typeId, Integer current, Double x, Double y) {
        if (typeId == null) {
            return Result.fail("缺少 typeId");
        }
        int pageNo = (current == null || current < 1) ? 1 : current;

        // 无坐标：分页取 id -> 聚合统计 -> 推荐排序
        if (x == null || y == null) {
            Page<Talent> page = query()
                    .select("id")
                    .eq("type_id", typeId)
                    .page(new Page<>(pageNo, SystemConstants.DEFAULT_PAGE_SIZE));
            List<Talent> idOnly = page.getRecords();
            if (idOnly == null || idOnly.isEmpty()) {
                return Result.ok(Collections.emptyList());
            }
            List<Long> ids = idOnly.stream().map(Talent::getId).collect(Collectors.toList());
            List<Talent> talents = getBaseMapper().selectTalentsWithStatsByIds(ids);
            return Result.ok(talentRecommendUtil.sortTalents(talents));
        }

        // 有坐标：先按距离分页取 id+distance -> 聚合统计 -> 融合距离排序
        int from = (pageNo - 1) * SystemConstants.DEFAULT_PAGE_SIZE;
        int end = pageNo * SystemConstants.DEFAULT_PAGE_SIZE;
        String key = TALENT_GEO_KEY + typeId;

        GeoResults<RedisGeoCommands.GeoLocation<String>> results = stringRedisTemplate.opsForGeo()
                .search(
                        key,
                        GeoReference.fromCoordinate(x, y),
                        new Distance(5000),
                        RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs().includeDistance().limit(end)
                );
        if (results == null) {
            return Result.ok(Collections.emptyList());
        }
        List<GeoResult<RedisGeoCommands.GeoLocation<String>>> list = results.getContent();
        if (list.size() <= from) {
            return Result.ok(Collections.emptyList());
        }

        List<Long> ids = new ArrayList<>(list.size());
        Map<String, Distance> distanceMap = new HashMap<>(list.size());
        list.stream().skip(from).forEach(r -> {
            String idStr = r.getContent().getName();
            ids.add(Long.valueOf(idStr));
            distanceMap.put(idStr, r.getDistance());
        });

        List<Talent> talents = getBaseMapper().selectTalentsWithStatsByIds(ids);
        for (Talent t : talents) {
            Distance d = distanceMap.get(t.getId().toString());
            if (d != null) {
                t.setDistance(d.getValue());
            }
        }
        return Result.ok(talentRecommendUtil.sortTalentsByDistanceAndScore(talents));
    }

    /**
     * 更新 Redis GEO 数据。
     * @param talentId 导师id（member）
     * @param oldTypeId 旧分类（用于移除旧 GEO key，允许为 null）
     * @param newTypeId 新分类（必须非 null）
     * @param x 经度（允许为 null，null 表示从 GEO 移除）
     * @param y 纬度（允许为 null，null 表示从 GEO 移除）
     */
    private void trySyncGeoOrMarkDirty(Long talentId, Long oldTypeId, Long newTypeId, Double x, Double y) {
        try {
            upsertGeo(talentId, oldTypeId, newTypeId, x, y);
            // 同步成功：清理 dirty 标记
            stringRedisTemplate.opsForSet().remove(GEO_SYNC_DIRTY_SET, talentId.toString());
        } catch (Exception e) {
            // 失败：标记 dirty，等待后台补偿任务重试
            try {
                stringRedisTemplate.opsForSet().add(GEO_SYNC_DIRTY_SET, talentId.toString());
            } catch (Exception ignored) {
            }
        }
    }

    private void upsertGeo(Long talentId, Long oldTypeId, Long newTypeId, Double x, Double y) {
        if (talentId == null || newTypeId == null) {
            return;
        }
        String member = talentId.toString();
        // 分类变更：先从旧 key 移除
        if (oldTypeId != null && !oldTypeId.equals(newTypeId)) {
            try {
                stringRedisTemplate.opsForGeo().remove(TALENT_GEO_KEY + oldTypeId, member);
            } catch (Exception e) {
                // 不影响主流程
            }
        }

        String newKey = TALENT_GEO_KEY + newTypeId;
        // 坐标缺失：从新 key 移除（用于“清空坐标/不参与附近搜索”）
        if (x == null || y == null) {
            try {
                stringRedisTemplate.opsForGeo().remove(newKey, member);
            } catch (Exception e) {
                // ignore
            }
            // 记录最后一次分类，便于后台补偿能清理旧 key
            stringRedisTemplate.opsForHash().put(GEO_TALENT_LAST_TYPE_HASH, member, newTypeId.toString());
            return;
        }
        // 写入/覆盖坐标
        stringRedisTemplate.opsForGeo().add(newKey, new Point(x, y), member);
        // 记录最后一次成功写入的分类
        stringRedisTemplate.opsForHash().put(GEO_TALENT_LAST_TYPE_HASH, member, newTypeId.toString());
    }
}
