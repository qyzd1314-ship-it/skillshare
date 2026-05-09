package com.skillshare.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 订单详情（用于调试与前端展示）
 */
@Data
public class CourseOrderDetailDTO {
    private Long orderId;
    private Long userId;
    private Long courseId;
    private Integer orderType;

    private Integer status;
    private String statusText;

    private Long payAmount;
    private Integer payType;
    private LocalDateTime createTime;
    private LocalDateTime payTime;
    private LocalDateTime lessonTime;
    private LocalDateTime completeTime;
    private LocalDateTime refundTime;
    private LocalDateTime updateTime;

    // 课程信息
    private String courseTitle;
    private Long talentId;
    private String talentName;

    // 时段信息（如果已预约）
    private Long slotId;
    private LocalDate slotDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private Integer slotType;

    // 预约信息（如果存在）
    private Long bookingId;
    private Integer bookingStatus;
    private String redeemCode;
}

