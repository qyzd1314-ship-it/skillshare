package com.skillshare.dto;

import lombok.Data;

@Data
public class CourseReviewCreateDTO {
    private Long orderId;
    private Integer rating; // 1~5
    private String content;
    private Integer isAnonymous; // 0/1
}

