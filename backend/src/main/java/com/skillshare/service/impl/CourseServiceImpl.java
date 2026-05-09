package com.skillshare.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.skillshare.dto.Result;
import com.skillshare.entity.Course;
import com.skillshare.entity.FlashCourse;
import com.skillshare.dto.CourseSearchItemDTO;
import com.skillshare.dto.FlashCourseListItemDTO;
import com.skillshare.mapper.CourseMapper;
import com.skillshare.service.IFlashCourseService;
import com.skillshare.service.ICourseService;
import com.skillshare.service.IUserCourseService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.skillshare.utils.RedisConstants.FLASH_COURSE_STOCK_KEY;

/**
 * <p>
 * 课程/服务 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class CourseServiceImpl extends ServiceImpl<CourseMapper, Course> implements ICourseService {

    @Resource
    private IFlashCourseService flashCourseService;
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private IUserCourseService userCourseService;

    @Override
    public Result queryCourseOfTalent(Long talentId) {
        // 查询课程信息
        List<Course> courses = getBaseMapper().queryCourseOfTalent(talentId);
        // 返回结果
        return Result.ok(courses);
    }

    @Override
    @Transactional
    public void addFlashCourse(Course course) {
        // 保存课程
        save(course);
        // 保存限时特惠信息
        FlashCourse flashCourse = new FlashCourse();
        flashCourse.setCourseId(course.getId());
        flashCourse.setStock(course.getStock());
        flashCourse.setBeginTime(course.getBeginTime());
        flashCourse.setEndTime(course.getEndTime());
        flashCourseService.save(flashCourse);
        // 保存到redis
        stringRedisTemplate.opsForValue().set(FLASH_COURSE_STOCK_KEY + course.getId(), course.getStock().toString());
    }

    @Override
    public Result queryMyPurchasedCourses(Long userId, Integer current, Integer pageSize) {
        if (userId == null) {
            return Result.fail("未登录");
        }
        int pageNo = (current == null || current < 1) ? 1 : current;
        int size = (pageSize == null || pageSize < 1) ? 10 : Math.min(pageSize, 50);
        int offset = (pageNo - 1) * size;
        List<Course> list = getBaseMapper().queryMyPurchasedCourses(userId, offset, size);
        for (Course c : list) {
            c.setContent(null);
        }
        return Result.ok(list);
    }

    @Override
    public Result searchCourses(String keyword, Long typeId, Integer courseType, Integer current, Integer pageSize, Long userIdOrNull) {
        int pageNo = (current == null || current < 1) ? 1 : current;
        int size = (pageSize == null || pageSize < 1) ? 10 : Math.min(pageSize, 50);
        int offset = (pageNo - 1) * size;

        List<CourseSearchItemDTO> list = getBaseMapper().searchCourses(keyword, typeId, courseType, offset, size);
        Long total = getBaseMapper().countSearchCourses(keyword, typeId, courseType);
        if (list == null || list.isEmpty()) {
            return Result.ok(java.util.Collections.emptyList(), total == null ? 0L : total);
        }

        // 批量标记是否已购（匿名则全 false）
        if (userIdOrNull != null) {
            java.util.List<Long> courseIds = list.stream().map(CourseSearchItemDTO::getCourseId).collect(java.util.stream.Collectors.toList());
            Set<Long> purchased = new HashSet<>(userCourseService.listPurchasedCourseIds(userIdOrNull, courseIds));
            for (CourseSearchItemDTO dto : list) {
                dto.setPurchased(purchased.contains(dto.getCourseId()));
            }
        } else {
            for (CourseSearchItemDTO dto : list) {
                dto.setPurchased(false);
            }
        }

        return Result.ok(list, total == null ? 0L : total);
    }

    @Override
    public Result listFlashCourses(String status, Integer current, Integer pageSize) {
        int pageNo = (current == null || current < 1) ? 1 : current;
        int size = (pageSize == null || pageSize < 1) ? 10 : Math.min(pageSize, 50);
        int offset = (pageNo - 1) * size;

        LocalDateTime now = LocalDateTime.now();
        List<FlashCourseListItemDTO> list = getBaseMapper().listFlashCourses(status, now, offset, size);
        Long total = getBaseMapper().countFlashCourses(status, now);
        if (list == null || list.isEmpty()) {
            return Result.ok(java.util.Collections.emptyList(), total == null ? 0L : total);
        }

        // 补充活动状态与剩余库存（优先 Redis）
        for (FlashCourseListItemDTO dto : list) {
            String flashStatus;
            if (dto.getBeginTime() != null && dto.getBeginTime().isAfter(now)) {
                flashStatus = "upcoming";
            } else if (dto.getEndTime() != null && dto.getEndTime().isBefore(now)) {
                flashStatus = "ended";
            } else {
                flashStatus = "ongoing";
            }
            dto.setFlashStatus(flashStatus);

            Integer remain = null;
            try {
                String v = stringRedisTemplate.opsForValue().get(FLASH_COURSE_STOCK_KEY + dto.getCourseId());
                if (v != null) {
                    remain = Integer.valueOf(v);
                }
            } catch (Exception ignored) {
            }
            dto.setRemainStock(remain != null ? remain : dto.getDbStock());
        }

        return Result.ok(list, total == null ? 0L : total);
    }
}
