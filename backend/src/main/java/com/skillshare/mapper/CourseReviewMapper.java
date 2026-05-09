package com.skillshare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.skillshare.entity.CourseReview;
import org.apache.ibatis.annotations.Select;

/**
 * <p>
 * 课程评价 Mapper
 * </p>
 */
public interface CourseReviewMapper extends BaseMapper<CourseReview> {

    @Select("SELECT COUNT(1) FROM tb_course_review WHERE order_id = #{orderId}")
    Integer countByOrderId(Long orderId);
}

