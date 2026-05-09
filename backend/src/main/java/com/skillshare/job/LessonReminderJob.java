package com.skillshare.job;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.skillshare.entity.LessonBooking;
import com.skillshare.entity.TimeSlot;
import com.skillshare.entity.User;
import com.skillshare.service.ILessonBookingService;
import com.skillshare.service.ITimeSlotService;
import com.skillshare.service.IUserService;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.skillshare.utils.SystemConstants.*;

/**
 * 课程提醒定时任务
 * 1. 上课前提醒（提前30分钟）
 * 2. 上课前提醒（提前5分钟）
 */
@Slf4j
@Component
public class LessonReminderJob {

    @Resource
    private ILessonBookingService lessonBookingService;

    @Resource
    private ITimeSlotService timeSlotService;

    @Resource
    private IUserService userService;

    @Resource
    private RedissonClient redissonClient;

    /**
     * 每5分钟检查一次即将开始的课程
     */
    @Scheduled(fixedRate = 5 * 60 * 1000)
    public void remindUpcomingLessons() {
        RLock lock = redissonClient.getLock(LOCK_REMINDER_JOB_KEY);
        try {
            boolean isLock = lock.tryLock(10, TimeUnit.SECONDS);
            if (!isLock) {
                log.debug("获取课程提醒锁失败，跳过本次执行");
                return;
            }

            LocalDateTime now = LocalDateTime.now();
            LocalDate today = LocalDate.now();

            // 查询今天待上课的预约
            List<LessonBooking> bookings = lessonBookingService.list(
                    Wrappers.<LessonBooking>query()
                            .eq("status", BOOKING_PENDING)
            );

            for (LessonBooking booking : bookings) {
                try {
                    TimeSlot slot = timeSlotService.getById(booking.getSlotId());
                    if (slot == null || !slot.getSlotDate().equals(today)) {
                        continue;
                    }

                    LocalDateTime lessonStartTime = LocalDateTime.of(slot.getSlotDate(), slot.getStartTime());
                    long minutesUntilLesson = java.time.Duration.between(now, lessonStartTime).toMinutes();

                    // 提前30分钟提醒
                    if (minutesUntilLesson <= 30 && minutesUntilLesson > 25) {
                        sendReminder(booking, slot, 30);
                    }
                    // 提前5分钟提醒
                    else if (minutesUntilLesson <= 5 && minutesUntilLesson > 0) {
                        sendReminder(booking, slot, 5);
                    }
                } catch (Exception e) {
                    log.error("发送课程提醒失败，预约id: {}", booking.getId(), e);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("课程提醒任务异常", e);
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 发送提醒（这里可以接入短信、推送等）
     */
    private void sendReminder(LessonBooking booking, TimeSlot slot, int minutesBefore) {
        User user = userService.getById(booking.getUserId());
        if (user == null) {
            return;
        }

        // TODO: 接入短信服务或推送服务
        // 示例：SMSUtil.send(user.getPhone(), "您的课程将在" + minutesBefore + "分钟后开始，请准时参加！");

        // 真实场景可接入短信/站内信/推送；默认不刷屏输出
        log.debug("已发送课程提醒(模拟)，用户: {}, 预约id: {}, 提前{}分钟", user.getNickName(), booking.getId(), minutesBefore);
    }
}
