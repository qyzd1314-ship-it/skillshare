package com.skillshare.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 限时特惠课程列表项（学员端活动页）
 */
@Data
public class FlashCourseListItemDTO {
    private Long courseId;
    private Long talentId;
    private String talentName;

    private String title;
    private String subTitle;
    private Integer courseType;
    private Long price;
    private Long originalPrice;

    private Integer dbStock;
    private Integer remainStock; // 优先取 Redis 库存
    private LocalDateTime beginTime;
    private LocalDateTime endTime;

    /**
     * upcoming/ongoing/ended
     */
    private String flashStatus;
}

