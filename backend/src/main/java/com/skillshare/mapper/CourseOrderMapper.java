package com.skillshare.mapper;

import com.skillshare.entity.CourseOrder;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 课程订单 Mapper 接口
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
public interface CourseOrderMapper extends BaseMapper<CourseOrder> {

    /**
     * Count my orders grouped by status.
     * Returns rows like: {status: 1, cnt: 3}
     */
    @Select("SELECT status, COUNT(*) AS cnt FROM tb_course_order WHERE user_id = #{userId} GROUP BY status")
    List<Map<String, Object>> countMyOrdersByStatus(@Param("userId") Long userId);

}
