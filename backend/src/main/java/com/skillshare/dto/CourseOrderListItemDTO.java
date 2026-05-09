package com.skillshare.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单列表项（我的订单分页返回）
 */
@Data
public class CourseOrderListItemDTO {
    private Long orderId;
    private Integer status;
    private String statusText;
    private Integer orderType;

    private Long payAmount;
    private Integer payType;

    private Long courseId;
    private String courseTitle;
    private Long talentId;
    private String talentName;

    private LocalDateTime createTime;
    private LocalDateTime payTime;
    private LocalDateTime refundTime;
}

