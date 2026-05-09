package com.skillshare.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 限时特惠下单后的订单预览信息（异步落库前即可返回给前端/调试工具查看）。
 */
@Data
public class CourseOrderPreviewDTO {

    private Long orderId;
    private Long courseId;
    private Long userId;

    /**
     * 订单类型 1-正价购买 2-限时特惠
     */
    private Integer orderType;

    /**
     * 订单状态 1-待支付 2-已支付 3-已预约 4-已取消 5-已完成 6-已退款
     */
    private Integer status;

    /**
     * 应付金额（分）
     */
    private Long payAmount;

    /**
     * 创建时间（预览时间，实际入库时间由消费者线程写入）
     */
    private LocalDateTime createTime;

    /**
     * 是否异步落库
     */
    private Boolean async;
}

