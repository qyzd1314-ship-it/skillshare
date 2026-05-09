package com.skillshare.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.skillshare.dto.CourseReviewCreateDTO;
import com.skillshare.dto.Result;
import com.skillshare.entity.CourseReview;

public interface ICourseReviewService extends IService<CourseReview> {

    Result createReview(CourseReviewCreateDTO dto);

    Result queryByCourseId(Long courseId, Integer current);
}

