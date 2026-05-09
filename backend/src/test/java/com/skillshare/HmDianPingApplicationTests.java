package com.skillshare;

import com.skillshare.entity.Talent;
import com.skillshare.service.impl.TalentServiceImpl;
import com.skillshare.utils.CacheClient;
import com.skillshare.utils.RedisIdWorker;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static com.skillshare.utils.RedisConstants.CACHE_TALENT_KEY;
import static com.skillshare.utils.RedisConstants.TALENT_GEO_KEY;

@SpringBootTest
class HmDianPingApplicationTests {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private CacheClient cacheClient;

    @Resource
    private TalentServiceImpl talentService;

    @Resource
    private RedisIdWorker redisIdWorker;

    private ExecutorService es = Executors.newFixedThreadPool(500);

    /**
     * 测试 Redis ID 生成器
     */
    @Test
    void testIdWorker() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(300);
        Runnable task = () -> {
            for (int i = 0; i < 100; i++) {
                long id = redisIdWorker.nextId("order");
                System.out.println("id=" + id);
            }
            latch.countDown();
        };
        long begin = System.currentTimeMillis();
        for (int i = 0; i < 300; i++) {
            es.submit(task);
        }
        latch.await();
        long end = System.currentTimeMillis();
        System.out.println("耗时=" + (end - begin));
    }

    /**
     * 测试缓存导师信息
     */
    @Test
    void testSaveTalent() {
        Talent talent = talentService.getById(1L);
        if (talent != null) {
            cacheClient.setWithLogicalExpire(CACHE_TALENT_KEY + 1L, talent, 10L, TimeUnit.SECONDS);
            System.out.println("导师信息已缓存: " + talent.getName());
        } else {
            System.out.println("未找到导师信息");
        }
    }

    /**
     * 加载导师地理位置数据到 Redis
     */
    @Test
    void loadTalentData() {
        // 1. 查询导师信息
        List<Talent> list = talentService.list();
        if (list == null || list.isEmpty()) {
            System.out.println("没有导师数据");
            return;
        }

        // 2. 把导师分组，按照 typeId 分组
        Map<Long, List<Talent>> map = list.stream().collect(Collectors.groupingBy(Talent::getTypeId));

        // 3. 分批完成写入 Redis
        for (Map.Entry<Long, List<Talent>> entry : map.entrySet()) {
            // 3.1. 获取类型 id
            Long typeId = entry.getKey();
            String key = TALENT_GEO_KEY + typeId;

            // 3.2. 获取同类型的导师集合
            List<Talent> value = entry.getValue();
            List<RedisGeoCommands.GeoLocation<String>> locations = new ArrayList<>(value.size());

            // 3.3. 写入 redis GEOADD key 经度 纬度 member
            for (Talent talent : value) {
                locations.add(new RedisGeoCommands.GeoLocation<>(
                        talent.getId().toString(),
                        new Point(talent.getX(), talent.getY())
                ));
            }
            stringRedisTemplate.opsForGeo().add(key, locations);
            System.out.println("已加载 " + value.size() + " 个导师到分类 " + typeId);
        }
    }

    /**
     * 测试 HyperLogLog 统计
     */
    @Test
    void testHyperLogLog() {
        String[] values = new String[1000];
        int j = 0;
        for (int i = 0; i < 1000000; i++) {
            j = i % 1000;
            values[j] = i + "user_";
            if (j == 999) {
                // 发送到 redis
                stringRedisTemplate.opsForHyperLogLog().add("hl1", values);
            }
        }
        // 统计
        Long count = stringRedisTemplate.opsForHyperLogLog().size("hl1");
        System.out.println("count=" + count);
    }
}

