package com.skillshare.utils;

import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import static com.skillshare.utils.RedisConstants.*;

@Slf4j
@Component
public class CacheClient {
    private final StringRedisTemplate stringRedisTemplate;
    public CacheClient(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }
    public void set(String key, Object value, Long time, TimeUnit unit){
        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(value),time,unit);
    }
    public void setWithLogicalExpire(String key, Object value, Long time, TimeUnit unit){
        //设置逻辑过期
        RedisData redisData = new RedisData();
        redisData.setData(value);
        redisData.setExpireTime(LocalDateTime.now().plusSeconds(unit.toSeconds(time)));
        //写入reids
        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(redisData));
    }
    public <R,ID> R queryWithPassThrough(String keyPrefix, ID id, Class<R> type,
                                         Function<ID,R> dbFallback,Long time, TimeUnit unit
    ){
        String key=keyPrefix + id;
        // 1.根据id查询
        String Json = stringRedisTemplate.opsForValue().get(key);
        // 2.判断是否存在
        if (StrUtil.isNotBlank(Json)){
            // 3.存在，返回
            return JSONUtil.toBean(Json, type);
        }
        if(Json != null){
            return null;
        }
        // 4.不存在，查询数据库
        R r= dbFallback.apply(id);
        // 5.不存在，返回错误
        if(r== null){
            //将空值写入reids
            stringRedisTemplate.opsForValue().set(key,"",CACHE_NULL_TTL, TimeUnit.MINUTES);
            return null;
        }
        // 6.存在，保存到redis
        this.set(key, r, time, unit);
        // 7.返回
        return r;
    }

    private static final ExecutorService CACHE_REBUILD_EXECUTOR = Executors.newFixedThreadPool(10);

    public <R,ID> R queryWithLogicalExpire(String keyPrefix,ID id,Class<R> type, Function<ID,R> dbFallback,Long time, TimeUnit unit){
        String key=keyPrefix + id;
        // 1.根据id查询
        String Json = stringRedisTemplate.opsForValue().get(key);
        // 2.判断是否存在
        if (StrUtil.isBlank(Json)){
            // 3.存在，返回
            return null;
        }
        //命中需要把json反序列化为对象
        RedisData reidsData = JSONUtil.toBean(Json, RedisData.class);
       R r= JSONUtil.toBean((JSONObject) reidsData.getData(), type);
        LocalDateTime expireTime = reidsData.getExpireTime();
        //判断是否过期
        if(LocalDateTime.now().isBefore(expireTime)){
            //未过期直接返回缓存数据
            return r;
        }
        //过期需要缓存重建
        //获取互斥锁
        String lockKey=LOCK_TALENT_KEY+ id;
        boolean isLock = tryLock(lockKey);
        //判断获取是否成功
        if(isLock){
            //再次判断缓存是否过期(doubleCheck),因为拿到的锁可能是其他线程重建缓存之后释放的锁
            // double check：可能已被其他线程重建
            String latestJson = stringRedisTemplate.opsForValue().get(key);
            if (StrUtil.isNotBlank(latestJson)) {
                try {
                    RedisData latestData = JSONUtil.toBean(latestJson, RedisData.class);
                    if (latestData.getExpireTime() != null && LocalDateTime.now().isBefore(latestData.getExpireTime())) {
                        return JSONUtil.toBean((JSONObject) latestData.getData(), type);
                    }
                } catch (Exception ignore) {
                    // ignore and rebuild
                }
            }
            //成功开启独立线程，获取缓存重建
            CACHE_REBUILD_EXECUTOR.submit(() -> {
                try {
                    //查询数据库
                    R r1 = dbFallback.apply(id);
                    //写入reids
                    this.setWithLogicalExpire(key, r1, time, unit);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }finally {
                    //释放锁
                    unLock(lockKey);
                }

            });

        }
        //失败，返回过期的商铺信息
        return r;
    }

    private boolean tryLock(String key){
        Boolean flag = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", 10,TimeUnit.SECONDS);
        return BooleanUtil.isTrue(flag);
    }
    private void unLock(String key){
        stringRedisTemplate.delete(key);
    }

}
