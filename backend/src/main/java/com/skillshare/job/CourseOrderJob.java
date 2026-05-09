package com.skillshare.job;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.skillshare.entity.CourseOrder;
import com.skillshare.entity.TimeSlot;
import com.skillshare.service.ICourseOrderService;
import com.skillshare.service.ITimeSlotService;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.skillshare.utils.SystemConstants.*;

/**
 * 课程订单定时任务
 * 1. 取消超时未支付的订单
 * 2. 自动确认已完成的订单
 */
@Slf4j
@Component
public class CourseOrderJob {

    @Resource
    private ICourseOrderService courseOrderService;

    @Resource
    private ITimeSlotService timeSlotService;

    @Resource
    private RedissonClient redissonClient;

    /**
     * 每5分钟检查一次超时未支付订单
     */
    @Scheduled(fixedRate = 5 * 60 * 1000)
    public void cancelTimeoutOrders() {
        RLock lock = redissonClient.getLock(LOCK_ORDER_JOB_KEY + "cancel");
        try {
            boolean isLock = lock.tryLock(10, TimeUnit.SECONDS);
            if (!isLock) {
                log.debug("获取取消超时订单锁失败，跳过本次执行");
                return;
            }

            LocalDateTime timeoutTime = LocalDateTime.now().minusMinutes(ORDER_TIMEOUT_MINUTES);

            // 查询超时未支付的订单
            List<CourseOrder> timeoutOrders = courseOrderService.list(
                    Wrappers.<CourseOrder>query()
                            .eq("status", ORDER_STATUS_PENDING_PAYMENT)
                            .lt("create_time", timeoutTime)
            );

            for (CourseOrder order : timeoutOrders) {
                try {
                    // 取消订单（含库存回补与标记回滚）
                    courseOrderService.cancelTimeoutUnpaidOrder(order.getId());

                    // 如果有关联时段，释放库存
                    if (order.getSlotId() != null) {
                        timeSlotService.update(null,
                                Wrappers.<TimeSlot>update()
                                        .setSql("booked = booked - 1")
                                        .eq("id", order.getSlotId())
                                        .gt("booked", 0));
                    }

                    log.info("取消超时订单成功，订单id: {}", order.getId());
                } catch (Exception e) {
                    log.error("取消超时订单失败，订单id: {}", order.getId(), e);
                }
            }

            if (timeoutOrders.isEmpty()) {
                log.debug("本次共取消 0 个超时订单");
            } else {
                log.info("本次共取消 {} 个超时订单", timeoutOrders.size());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("取消超时订单任务异常", e);
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 每小时检查一次已完成的订单，自动确认
     */
    @Scheduled(cron = "0 0 * * * ?")
    public void autoCompleteOrders() {
        RLock lock = redissonClient.getLock(LOCK_ORDER_JOB_KEY + "complete");
        try {
            boolean isLock = lock.tryLock(10, TimeUnit.SECONDS);
            if (!isLock) {
                log.debug("获取自动完成订单锁失败，跳过本次执行");
                return;
            }

            LocalDateTime completeTime = LocalDateTime.now().minusHours(ORDER_AUTO_COMPLETE_HOURS);

            // 查询已上课但未完成的订单
            List<CourseOrder> orders = courseOrderService.list(
                    Wrappers.<CourseOrder>query()
                            .eq("status", ORDER_STATUS_BOOKED)
                            .lt("create_time", completeTime)
            );

            for (CourseOrder order : orders) {
                try {
                    // 自动完成订单
                    order.setStatus(ORDER_STATUS_COMPLETED);
                    order.setCompleteTime(LocalDateTime.now());
                    order.setUpdateTime(LocalDateTime.now());
                    courseOrderService.updateById(order);

                    log.info("自动完成订单成功，订单id: {}", order.getId());
                } catch (Exception e) {
                    log.error("自动完成订单失败，订单id: {}", order.getId(), e);
                }
            }

            if (orders.isEmpty()) {
                log.debug("本次共自动完成 0 个订单");
            } else {
                log.info("本次共自动完成 {} 个订单", orders.size());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("自动完成订单任务异常", e);
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }
}
