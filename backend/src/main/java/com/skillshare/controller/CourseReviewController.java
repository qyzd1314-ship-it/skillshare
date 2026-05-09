package com.skillshare.controller;

import com.skillshare.dto.CourseReviewCreateDTO;
import com.skillshare.dto.Result;
import com.skillshare.service.ICourseReviewService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

@RestController
@RequestMapping("/course-review")
public class CourseReviewController {

    @Resource
    private ICourseReviewService courseReviewService;

    /**
     * 创建评价（需要登录，且订单已完成）
     */
    @PostMapping
    public Result create(@RequestBody CourseReviewCreateDTO dto) {
        return courseReviewService.createReview(dto);
    }

    /**
     * 查询课程评价（公开）
     */
    @GetMapping("/of/course/{courseId}")
    public Result ofCourse(@PathVariable("courseId") Long courseId,
                           @RequestParam(value = "current", defaultValue = "1") Integer current) {
        return courseReviewService.queryByCourseId(courseId, current);
    }
}

