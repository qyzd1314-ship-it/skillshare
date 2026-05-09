package com.skillshare.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.skillshare.entity.UserCourse;

public interface IUserCourseService extends IService<UserCourse> {
    boolean hasPurchased(Long userId, Long courseId);

    void grant(Long userId, Long courseId);

    void revoke(Long userId, Long courseId);

    java.util.List<Long> listPurchasedCourseIds(Long userId, java.util.List<Long> courseIds);
}
