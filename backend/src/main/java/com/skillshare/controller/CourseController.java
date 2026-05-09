package com.skillshare.controller;


import com.skillshare.dto.Result;
import com.skillshare.entity.Course;
import com.skillshare.service.ICourseService;
import com.skillshare.service.IUserCourseService;
import com.skillshare.utils.UserHolder;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * <p>
 * 课程/服务 前端控制器
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@RestController
@RequestMapping("/course")
public class CourseController {

    @Resource
    private ICourseService courseService;

    @Resource
    private IUserCourseService userCourseService;

    /**
     * 新增普通课程
     * @param course 课程信息
     * @return 课程id
     */
    @PostMapping
    public Result addCourse(@RequestBody Course course) {
        courseService.save(course);
        return Result.ok(course.getId());
    }

    /**
     * 新增限时特惠课程
     * @param course 课程信息，包含限时特惠信息
     * @return 课程id
     */
    @PostMapping("flash")
    public Result addFlashCourse(@RequestBody Course course) {
        courseService.addFlashCourse(course);
        return Result.ok(course.getId());
    }

    /**
     * 查询导师的课程列表
     * @param talentId 导师id
     * @return 课程列表
     */
    @GetMapping("/list/{talentId}")
    public Result queryCourseOfTalent(@PathVariable("talentId") Long talentId) {
        return courseService.queryCourseOfTalent(talentId);
    }

    /**
     * 课程公开详情（不返回付费内容）
     */
    @GetMapping("/{courseId}")
    public Result detail(@PathVariable("courseId") Long courseId) {
        Course course = courseService.getById(courseId);
        if (course == null) {
            return Result.fail("课程不存在");
        }
        // 不泄露内容正文
        course.setContent(null);

        // 方便小程序展示“是否已购”（不强依赖登录拦截器）
        boolean purchased = false;
        if (UserHolder.getUser() != null) {
            purchased = userCourseService.hasPurchased(UserHolder.getUser().getId(), courseId);
        }
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        data.put("course", course);
        data.put("purchased", purchased);
        return Result.ok(data);
    }

    /**
     * 课程付费内容访问（需要登录且已购）
     */
    @GetMapping("/{courseId}/content")
    public Result content(@PathVariable("courseId") Long courseId) {
        if (UserHolder.getUser() == null) {
            return Result.fail("未登录");
        }
        Long userId = UserHolder.getUser().getId();
        if (!userCourseService.hasPurchased(userId, courseId)) {
            return Result.fail("未购买该课程");
        }
        Course course = courseService.getById(courseId);
        if (course == null) {
            return Result.fail("课程不存在");
        }
        return Result.ok(course.getContent());
    }

    /**
     * 我的已购课程（给小程序“我的课程”用）
     */
    @GetMapping("/my")
    public Result my(@RequestParam(value = "current", defaultValue = "1") Integer current,
                     @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        if (UserHolder.getUser() == null) {
            return Result.fail("未登录");
        }
        return courseService.queryMyPurchasedCourses(UserHolder.getUser().getId(), current, pageSize);
    }

    /**
     * 学员端：课程搜索/筛选（公开接口，带 token 可返回 purchased 标记）
     * 参数：keyword/typeId/courseType 可选
     */
    @GetMapping("/search")
    public Result search(@RequestParam(value = "keyword", required = false) String keyword,
                         @RequestParam(value = "typeId", required = false) Long typeId,
                         @RequestParam(value = "courseType", required = false) Integer courseType,
                         @RequestParam(value = "current", defaultValue = "1") Integer current,
                         @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        Long userId = UserHolder.getUser() != null ? UserHolder.getUser().getId() : null;
        return courseService.searchCourses(keyword, typeId, courseType, current, pageSize, userId);
    }

    /**
     * 学员端：限时特惠活动列表（公开）
     * status: upcoming/ongoing/ended/all (可选，默认 all)
     */
    @GetMapping("/flash/list")
    public Result flashList(@RequestParam(value = "status", defaultValue = "all") String status,
                            @RequestParam(value = "current", defaultValue = "1") Integer current,
                            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return courseService.listFlashCourses(status, current, pageSize);
    }
}
