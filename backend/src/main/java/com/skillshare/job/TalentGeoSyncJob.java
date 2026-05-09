package com.skillshare.job;

import com.skillshare.entity.Talent;
import com.skillshare.service.ITalentService;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Set;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import static com.skillshare.utils.RedisConstants.*;

/**
 * GEO 写链路补偿任务：
 * - Talent create/update 同步写 GEO 失败时，会把 talentId 放入 geo:sync:dirty
 * - 任务定时扫描 dirty 集合，重试对齐 Redis GEO，并维护 lastType（用于分类变更清理旧 key）
 */
@Slf4j
@Component
public class TalentGeoSyncJob {

    private static final int BATCH_SIZE = 100;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private ITalentService talentService;

    @Resource
    private RedissonClient redissonClient;

    @Scheduled(fixedRate = 60_000)
    public void syncDirtyGeo() {
        RLock lock = redissonClient.getLock("lock:geo:sync");
        try {
            boolean ok = lock.tryLock(2, 10, TimeUnit.SECONDS);
            if (!ok) {
                return;
            }

            Set<String> ids = stringRedisTemplate.opsForSet().distinctRandomMembers(GEO_SYNC_DIRTY_SET, BATCH_SIZE);
            if (ids == null || ids.isEmpty()) {
                return;
            }

            for (String idStr : ids) {
                if (idStr == null) {
                    continue;
                }
                Long id;
                try {
                    id = Long.valueOf(idStr);
                } catch (Exception e) {
                    stringRedisTemplate.opsForSet().remove(GEO_SYNC_DIRTY_SET, idStr);
                    continue;
                }

                try {
                    Talent t = talentService.getById(id);
                    if (t == null || t.getTypeId() == null) {
                        // 不存在或数据异常，清理 dirty
                        stringRedisTemplate.opsForSet().remove(GEO_SYNC_DIRTY_SET, idStr);
                        continue;
                    }

                    // 读取上一次成功写入的分类（用于分类变更时清理旧 key）
                    Object lastTypeObj = stringRedisTemplate.opsForHash().get(GEO_TALENT_LAST_TYPE_HASH, idStr);
                    Long lastType = null;
                    if (lastTypeObj != null) {
                        try {
                            lastType = Long.valueOf(lastTypeObj.toString());
                        } catch (Exception ignored) {
                        }
                    }

                    // 分类变更清理旧 key
                    if (lastType != null && !Objects.equals(lastType, t.getTypeId())) {
                        try {
                            stringRedisTemplate.opsForGeo().remove(TALENT_GEO_KEY + lastType, idStr);
                        } catch (Exception ignored) {
                        }
                    }

                    String newKey = TALENT_GEO_KEY + t.getTypeId();
                    if (t.getX() == null || t.getY() == null) {
                        // 坐标缺失：从新 key 移除
                        try {
                            stringRedisTemplate.opsForGeo().remove(newKey, idStr);
                        } catch (Exception ignored) {
                        }
                    } else {
                        stringRedisTemplate.opsForGeo().add(newKey, new org.springframework.data.geo.Point(t.getX(), t.getY()), idStr);
                    }

                    // 更新 lastType 并移除 dirty
                    stringRedisTemplate.opsForHash().put(GEO_TALENT_LAST_TYPE_HASH, idStr, t.getTypeId().toString());
                    stringRedisTemplate.opsForSet().remove(GEO_SYNC_DIRTY_SET, idStr);
                } catch (Exception e) {
                    // 留在 dirty 集合中，等待下次重试
                    log.debug("GEO 补偿同步失败，talentId={}, msg={}", idStr, e.getMessage());
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }
}
