package com.skillshare.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.skillshare.entity.UserCourse;
import com.skillshare.mapper.UserCourseMapper;
import com.skillshare.service.IUserCourseService;
import org.springframework.stereotype.Service;

@Service
public class UserCourseServiceImpl extends ServiceImpl<UserCourseMapper, UserCourse> implements IUserCourseService {

    @Override
    public boolean hasPurchased(Long userId, Long courseId) {
        if (userId == null || courseId == null) {
            return false;
        }
        Integer c = getBaseMapper().countPurchased(userId, courseId);
        return c != null && c > 0;
    }

    @Override
    public void grant(Long userId, Long courseId) {
        if (userId == null || courseId == null) {
            return;
        }
        getBaseMapper().insertIgnore(userId, courseId);
    }

    @Override
    public void revoke(Long userId, Long courseId) {
        if (userId == null || courseId == null) {
            return;
        }
        getBaseMapper().deleteByUserAndCourse(userId, courseId);
    }

    @Override
    public java.util.List<Long> listPurchasedCourseIds(Long userId, java.util.List<Long> courseIds) {
        if (userId == null || courseIds == null || courseIds.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        return getBaseMapper().selectPurchasedCourseIds(userId, courseIds);
    }
}
