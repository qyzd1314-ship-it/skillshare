package com.skillshare.utils;

public class RedisConstants {
    public static final String LOGIN_CODE_KEY = "login:code:";
    public static final Long LOGIN_CODE_TTL = 2L;
    public static final String LOGIN_USER_KEY = "login:token:";
    public static final Long LOGIN_USER_TTL = 30L;

    public static final Long CACHE_NULL_TTL = 2L;

    // 导师相关缓存
    public static final Long CACHE_TALENT_TTL = 30L;
    public static final String CACHE_TALENT_KEY = "cache:talent:";

    public static final String LOCK_TALENT_KEY = "lock:talent:";
    public static final Long LOCK_TALENT_TTL = 10L;

    // 限时特惠课程库存
    public static final String FLASH_COURSE_STOCK_KEY = "flash:course:stock:";

    // 学习心得点赞
    public static final String SHOWCASE_LIKED_KEY = "showcase:liked:";

    // 关注动态Feed
    public static final String FEED_KEY = "feed:";

    // 导师地理位置
    public static final String TALENT_GEO_KEY = "talent:geo:";

    // GEO 同步补偿：待同步的导师集合 + 最近一次成功写入 GEO 的分类记录
    public static final String GEO_SYNC_DIRTY_SET = "geo:sync:dirty";
    public static final String GEO_TALENT_LAST_TYPE_HASH = "geo:talent:lastType";

    // 用户签到
    public static final String USER_SIGN_KEY = "sign:";

    // 课程订单相关
    public static final String COURSE_ORDER_KEY = "course:order:";
    public static final String COURSE_ORDER_LOCK_KEY = "lock:course:order:";

    // 预约时段锁
    public static final String LOCK_TIME_SLOT_KEY = "lock:time:slot:";

    // 秒杀订单处理队列
    public static final String FLASH_COURSE_ORDER_STREAM = "flash:course:orders";

    // 秒杀/限时特惠：一人一单集合 key 前缀（Lua 脚本使用）
    public static final String FLASH_COURSE_ORDER_USER_SET_KEY = "flash:course:order:";
}
