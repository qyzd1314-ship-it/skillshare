package com.skillshare.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 课程评价/打分
 * </p>
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("tb_course_review")
public class CourseReview implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long orderId;
    private Long userId;
    private Long talentId;
    private Long courseId;

    /**
     * 评分 1~5
     */
    private Integer rating;

    private String content;

    /**
     * 是否匿名 0-否 1-是
     */
    private Integer isAnonymous;

    private LocalDateTime createTime;
}

