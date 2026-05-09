package com.skillshare.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.skillshare.dto.CourseReviewCreateDTO;
import com.skillshare.dto.Result;
import com.skillshare.dto.UserDTO;
import com.skillshare.entity.Course;
import com.skillshare.entity.CourseOrder;
import com.skillshare.entity.CourseReview;
import com.skillshare.entity.Talent;
import com.skillshare.entity.User;
import com.skillshare.mapper.CourseReviewMapper;
import com.skillshare.service.ICourseOrderService;
import com.skillshare.service.ICourseReviewService;
import com.skillshare.service.ICourseService;
import com.skillshare.service.ITalentService;
import com.skillshare.service.IUserService;
import com.skillshare.utils.SystemConstants;
import com.skillshare.utils.UserHolder;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CourseReviewServiceImpl extends ServiceImpl<CourseReviewMapper, CourseReview> implements ICourseReviewService {

    @Resource
    private ICourseOrderService courseOrderService;
    @Resource
    private ICourseService courseService;
    @Resource
    private ITalentService talentService;
    @Resource
    private IUserService userService;
    @Resource
    private RedissonClient redissonClient;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result createReview(CourseReviewCreateDTO dto) {
        UserDTO user = UserHolder.getUser();
        if (user == null) {
            return Result.fail("未登录");
        }
        if (dto == null || dto.getOrderId() == null) {
            return Result.fail("缺少 orderId");
        }
        if (dto.getRating() == null || dto.getRating() < 1 || dto.getRating() > 5) {
            return Result.fail("rating 必须在 1~5");
        }
        if (dto.getContent() != null && dto.getContent().length() > 1024) {
            return Result.fail("评价内容过长");
        }

        Long orderId = dto.getOrderId();
        RLock lock = redissonClient.getLock("lock:course:review:" + orderId);
        lock.lock();
        try {
            Integer already = getBaseMapper().countByOrderId(orderId);
            if (already != null && already > 0) {
                return Result.fail("该订单已评价");
            }

            CourseOrder order = courseOrderService.getById(orderId);
            if (order == null) {
                return Result.fail("订单不存在");
            }
            if (!user.getId().equals(order.getUserId())) {
                return Result.fail("无权评价该订单");
            }
            if (order.getStatus() == null || order.getStatus() != SystemConstants.ORDER_STATUS_COMPLETED) {
                return Result.fail("订单未完成，无法评价");
            }
            if (order.getCourseId() == null) {
                return Result.fail("订单课程信息异常");
            }

            Course course = courseService.getById(order.getCourseId());
            if (course == null) {
                return Result.fail("课程不存在");
            }
            if (course.getTalentId() == null) {
                return Result.fail("课程导师信息异常");
            }
            Talent talent = talentService.getById(course.getTalentId());
            if (talent == null) {
                return Result.fail("导师不存在");
            }

            CourseReview review = new CourseReview();
            review.setOrderId(orderId);
            review.setUserId(user.getId());
            review.setCourseId(course.getId());
            review.setTalentId(talent.getId());
            review.setRating(dto.getRating());
            review.setContent(StrUtil.blankToDefault(dto.getContent(), null));
            review.setIsAnonymous(dto.getIsAnonymous() != null ? dto.getIsAnonymous() : 0);
            review.setCreateTime(LocalDateTime.now());
            save(review);

            // 增量更新导师评分与评价数
            int rating10 = dto.getRating() * 10;
            // MySQL UPDATE 表达式使用的是旧值：score/comments
            talentService.update()
                    .eq("id", talent.getId())
                    .setSql("score = ROUND((score * comments + " + rating10 + ") / (comments + 1))")
                    .setSql("comments = comments + 1")
                    .update();

            return Result.ok(review.getId());
        } finally {
            lock.unlock();
        }
    }

    @Override
    public Result queryByCourseId(Long courseId, Integer current) {
        if (courseId == null) {
            return Result.fail("缺少 courseId");
        }
        int pageNo = (current == null || current < 1) ? 1 : current;
        Page<CourseReview> page = query()
                .eq("course_id", courseId)
                .orderByDesc("create_time")
                .page(new Page<>(pageNo, SystemConstants.MAX_PAGE_SIZE));
        List<CourseReview> records = page.getRecords();
        // 轻量补充用户昵称头像（匿名则不返回）
        for (CourseReview r : records) {
            if (r.getIsAnonymous() != null && r.getIsAnonymous() == 1) {
                continue;
            }
            User u = userService.getById(r.getUserId());
            // 不改表结构，这里不回填到 entity，前端可以按 userId 再查 /user/{id}；先保持接口简单
        }
        return Result.ok(records, page.getTotal());
    }
}

