package com.skillshare.utils;

public class SystemConstants {
    public static final String IMAGE_UPLOAD_DIR = "D:\\nginx-1.18.0\\html\\skillshare\\imgs\\";
    public static final String USER_NICK_NAME_PREFIX = "user_";
    public static final int DEFAULT_PAGE_SIZE = 5;
    public static final int MAX_PAGE_SIZE = 10;

    /** ==================== 预约单状态 ==================== */
    /** 预约单：待履约 */
    public static final int BOOKING_PENDING = 1;
    /** 预约单：已核销 */
    public static final int BOOKING_REDEEMED = 2;
    /** 预约单：已取消 */
    public static final int BOOKING_CANCELLED = 3;
    /** 预约单：已过期 */
    public static final int BOOKING_EXPIRED = 4;

    /** ==================== 订单状态 ==================== */
    /** 订单：待支付 */
    public static final int ORDER_STATUS_PENDING_PAYMENT = 1;
    /** 订单：已支付 */
    public static final int ORDER_STATUS_PAID = 2;
    /** 订单：已预约 */
    public static final int ORDER_STATUS_BOOKED = 3;
    /** 订单：已取消 */
    public static final int ORDER_STATUS_CANCELLED = 4;
    /** 订单：已完成 */
    public static final int ORDER_STATUS_COMPLETED = 5;
    /** 订单：已退款 */
    public static final int ORDER_STATUS_REFUNDED = 6;

    /** ==================== 交易类型 ==================== */
    /** 交易：充值 */
    public static final int TRANSACTION_TYPE_RECHARGE = 1;
    /** 交易：消费 */
    public static final int TRANSACTION_TYPE_EXPEND = 2;
    /** 交易：收入 */
    public static final int TRANSACTION_TYPE_INCOME = 3;
    /** 交易：提现 */
    public static final int TRANSACTION_TYPE_WITHDRAW = 4;
    /** 交易：退款 */
    public static final int TRANSACTION_TYPE_REFUND = 5;

    /** ==================== 交易状态 ==================== */
    /** 交易：处理中 */
    public static final int TRANSACTION_STATUS_PENDING = 0;
    /** 交易：成功 */
    public static final int TRANSACTION_STATUS_SUCCESS = 1;
    /** 交易：失败 */
    public static final int TRANSACTION_STATUS_FAILED = 2;

    /** ==================== 幂等业务类型 ==================== */
    /** 幂等登记：创建预约 */
    public static final String IDEM_BIZ_BOOKING_CREATE = "BOOKING_CREATE";
    /** 幂等登记：创建订单 */
    public static final String IDEM_BIZ_ORDER_CREATE = "ORDER_CREATE";

    /** ==================== 分布式锁Key ==================== */
    /** 锁：钱包操作 */
    public static final String LOCK_WALLET_KEY = "lock:wallet:";
    /** 锁：订单任务 */
    public static final String LOCK_ORDER_JOB_KEY = "lock:order:job:";
    /** 锁：提醒任务 */
    public static final String LOCK_REMINDER_JOB_KEY = "lock:reminder:job";
    /** 锁：课程库存 */
    public static final String LOCK_COURSE_STOCK_KEY = "lock:course:stock:";

    /** ==================== 业务配置 ==================== */
    /** 订单超时时间（分钟） */
    public static final int ORDER_TIMEOUT_MINUTES = 30;
    /** 订单自动完成时间（小时） */
    public static final int ORDER_AUTO_COMPLETE_HOURS = 24;
    /** 课程提醒时间（分钟） */
    public static final int LESSON_REMINDER_MINUTES = 30;
    /** 秒杀课程提前预热时间（分钟） */
    public static final int FLASH_COURSE_PREHEAT_MINUTES = 60;

    /** ==================== 评分计算权重 ==================== */
    /** 导师评分权重：评分 */
    public static final double TALENT_SCORE_WEIGHT_RATING = 0.4;
    /** 导师评分权重：订单数 */
    public static final double TALENT_SCORE_WEIGHT_ORDERS = 0.3;
    /** 导师评分权重：好评率 */
    public static final double TALENT_SCORE_WEIGHT_GOOD_RATE = 0.3;
}
