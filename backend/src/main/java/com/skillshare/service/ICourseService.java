package com.skillshare.service;

import com.skillshare.dto.Result;
import com.skillshare.entity.Course;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 课程/服务 服务类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
public interface ICourseService extends IService<Course> {

    Result queryCourseOfTalent(Long talentId);

    void addFlashCourse(Course course);

    /**
     * 我的已购课程列表（分页）
     */
    Result queryMyPurchasedCourses(Long userId, Integer current, Integer pageSize);

    /**
     * 课程搜索（学员端）
     */
    Result searchCourses(String keyword, Long typeId, Integer courseType, Integer current, Integer pageSize, Long userIdOrNull);

    /**
     * 限时特惠列表（学员端活动页）
     */
    Result listFlashCourses(String status, Integer current, Integer pageSize);
}
