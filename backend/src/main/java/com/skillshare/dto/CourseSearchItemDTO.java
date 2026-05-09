package com.skillshare.dto;

import lombok.Data;

/**
 * 课程搜索/列表项（学员端）
 */
@Data
public class CourseSearchItemDTO {
    private Long courseId;
    private Long talentId;
    private String talentName;

    private String title;
    private String subTitle;
    private Integer courseType;
    private Long price;
    private Long originalPrice;

    /**
     * 是否已购（带 token 时返回，匿名访问默认为 false）
     */
    private Boolean purchased;
}

