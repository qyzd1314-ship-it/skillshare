package com.skillshare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.skillshare.entity.UserCourse;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface UserCourseMapper extends BaseMapper<UserCourse> {

    @Insert("INSERT IGNORE INTO tb_user_course(user_id, course_id) VALUES(#{userId}, #{courseId})")
    int insertIgnore(@Param("userId") Long userId, @Param("courseId") Long courseId);

    @Delete("DELETE FROM tb_user_course WHERE user_id = #{userId} AND course_id = #{courseId}")
    int deleteByUserAndCourse(@Param("userId") Long userId, @Param("courseId") Long courseId);

    @Select("SELECT COUNT(1) FROM tb_user_course WHERE user_id = #{userId} AND course_id = #{courseId}")
    Integer countPurchased(@Param("userId") Long userId, @Param("courseId") Long courseId);

    @Select({
            "<script>",
            "SELECT course_id FROM tb_user_course WHERE user_id = #{userId} AND course_id IN",
            "<foreach collection='courseIds' item='cid' open='(' separator=',' close=')'>",
            "  #{cid}",
            "</foreach>",
            "</script>"
    })
    List<Long> selectPurchasedCourseIds(@Param("userId") Long userId, @Param("courseIds") List<Long> courseIds);
}
