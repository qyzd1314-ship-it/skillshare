package com.skillshare.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.skillshare.dto.BookingCreateDTO;
import com.skillshare.dto.Result;
import com.skillshare.entity.CourseOrder;
import com.skillshare.entity.LessonBooking;
import com.skillshare.entity.TimeSlot;
import com.skillshare.mapper.CourseOrderMapper;
import com.skillshare.mapper.LessonBookingMapper;
import com.skillshare.mapper.TimeSlotMapper;
import com.skillshare.service.ILessonBookingService;
import com.skillshare.utils.SystemConstants;
import com.skillshare.utils.UserHolder;
import cn.hutool.core.util.StrUtil;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.Objects;

@Service
public class LessonBookingServiceImpl extends ServiceImpl<LessonBookingMapper, LessonBooking> implements ILessonBookingService {

    @Resource
    private RedissonClient redissonClient;
    @Resource
    private LessonBookingCreationTransactional lessonBookingCreationTransactional;
    @Resource
    private CourseOrderMapper courseOrderMapper;
    @Resource
    private TimeSlotMapper timeSlotMapper;

    @Override
    public Result createBooking(BookingCreateDTO dto, String idempotencyKey) {
        if (StrUtil.isBlank(idempotencyKey)) {
            return Result.fail("请携带请求头 Idempotency-Key");
        }
        if (dto.getSlotId() == null) {
            return Result.fail("缺少时段 slotId");
        }
        Long userId = UserHolder.getUser().getId();
        RLock lock = redissonClient.getLock("lock:lesson:booking:slot:" + dto.getSlotId());
        lock.lock();
        try {
            return lessonBookingCreationTransactional.create(dto, idempotencyKey, userId);
        } finally {
            lock.unlock();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result redeem(Long bookingId, String redeemCode) {
        if (StrUtil.isBlank(redeemCode)) {
            return Result.fail("请提供核销码 redeemCode");
        }
        Long userId = UserHolder.getUser().getId();
        LessonBooking booking = getById(bookingId);
        if (booking == null) {
            return Result.fail("预约不存在");
        }
        if (!booking.getUserId().equals(userId)) {
            return Result.fail("无权操作该预约");
        }
        if (!Objects.equals(booking.getStatus(), SystemConstants.BOOKING_PENDING)) {
            return Result.fail("当前状态不可核销");
        }
        if (!redeemCode.equals(booking.getRedeemCode())) {
            return Result.fail("核销码错误");
        }
        booking.setStatus(SystemConstants.BOOKING_REDEEMED);
        booking.setCompleteTime(LocalDateTime.now());
        updateById(booking);

        if (booking.getCourseOrderId() != null) {
            courseOrderMapper.update(null,
                    Wrappers.<CourseOrder>update()
                            .eq("id", booking.getCourseOrderId())
                            .set("status", 5)
                            .set("complete_time", LocalDateTime.now())
                            .set("update_time", LocalDateTime.now()));
        }
        return Result.ok(booking);
    }

    @Override
    public Result listMyBookings() {
        Long userId = UserHolder.getUser().getId();
        return Result.ok(list(Wrappers.<LessonBooking>query()
                .eq("user_id", userId)
                .orderByDesc("create_time")));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result cancel(Long bookingId) {
        if (bookingId == null) {
            return Result.fail("缺少预约id");
        }
        Long userId = UserHolder.getUser().getId();
        LessonBooking booking = getById(bookingId);
        if (booking == null) {
            return Result.fail("预约不存在");
        }
        if (!userId.equals(booking.getUserId())) {
            return Result.fail("无权操作该预约");
        }
        if (!Objects.equals(booking.getStatus(), SystemConstants.BOOKING_PENDING)) {
            return Result.fail("当前状态不可取消");
        }
        if (booking.getSlotId() == null) {
            return Result.fail("预约时段异常");
        }

        // 锁住时段，避免与创建/改期并发
        RLock lock = redissonClient.getLock("lock:lesson:booking:slot:" + booking.getSlotId());
        lock.lock();
        try {
            // 1) 预约取消
            booking.setStatus(SystemConstants.BOOKING_CANCELLED);
            booking.setCompleteTime(LocalDateTime.now());
            updateById(booking);

            // 2) 释放时段名额
            timeSlotMapper.update(null,
                    Wrappers.<TimeSlot>update()
                            .setSql("booked = booked - 1")
                            .eq("id", booking.getSlotId())
                            .gt("booked", 0));

            // 3) 订单回退到“已支付”（简单版：取消预约后允许退款）
            if (booking.getCourseOrderId() != null) {
                courseOrderMapper.update(null,
                        Wrappers.<CourseOrder>update()
                                .eq("id", booking.getCourseOrderId())
                                .eq("user_id", userId)
                                .eq("status", SystemConstants.ORDER_STATUS_BOOKED)
                                .set("status", SystemConstants.ORDER_STATUS_PAID)
                                .set("slot_id", null)
                                .set("lesson_time", null)
                                .set("update_time", LocalDateTime.now()));
            }

            return Result.ok(booking);
        } finally {
            lock.unlock();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result reschedule(Long bookingId, Long newSlotId) {
        if (bookingId == null) {
            return Result.fail("缺少预约id");
        }
        if (newSlotId == null) {
            return Result.fail("缺少新时段 newSlotId");
        }
        Long userId = UserHolder.getUser().getId();
        LessonBooking booking = getById(bookingId);
        if (booking == null) {
            return Result.fail("预约不存在");
        }
        if (!userId.equals(booking.getUserId())) {
            return Result.fail("无权操作该预约");
        }
        if (!Objects.equals(booking.getStatus(), SystemConstants.BOOKING_PENDING)) {
            return Result.fail("当前状态不可改期");
        }
        if (booking.getSlotId() == null) {
            return Result.fail("预约时段异常");
        }
        if (Objects.equals(booking.getSlotId(), newSlotId)) {
            return Result.ok(booking);
        }

        TimeSlot newSlot = timeSlotMapper.selectById(newSlotId);
        if (newSlot == null) {
            return Result.fail("新时段不存在");
        }
        if (!Objects.equals(newSlot.getTalentId(), booking.getTalentId())) {
            return Result.fail("不允许更换到其它导师的时段");
        }
        if (newSlot.getSlotDate() != null && newSlot.getSlotDate().isBefore(java.time.LocalDate.now())) {
            return Result.fail("新时段已过期");
        }
        if (!Objects.equals(newSlot.getStatus(), 1)) {
            return Result.fail("新时段未开放");
        }

        // 同时锁住旧/新时段，按id排序避免死锁
        Long a = booking.getSlotId();
        Long b = newSlotId;
        Long first = a < b ? a : b;
        Long second = a < b ? b : a;
        RLock lock1 = redissonClient.getLock("lock:lesson:booking:slot:" + first);
        RLock lock2 = redissonClient.getLock("lock:lesson:booking:slot:" + second);
        lock1.lock();
        lock2.lock();
        try {
            // 1) 占用新时段名额（booked < capacity）
            int rows = timeSlotMapper.update(null,
                    Wrappers.<TimeSlot>update()
                            .setSql("booked = booked + 1")
                            .eq("id", newSlotId)
                            .apply("booked < capacity"));
            if (rows != 1) {
                return Result.fail("新时段已约满");
            }

            // 2) 释放旧时段名额
            timeSlotMapper.update(null,
                    Wrappers.<TimeSlot>update()
                            .setSql("booked = booked - 1")
                            .eq("id", booking.getSlotId())
                            .gt("booked", 0));

            // 3) 更新预约记录
            booking.setSlotId(newSlotId);
            booking.setRedeemCode(cn.hutool.core.util.RandomUtil.randomString(16));
            updateById(booking);

            // 4) 同步订单的 slotId/lessonTime
            if (booking.getCourseOrderId() != null) {
                LocalDateTime lessonTime = null;
                if (newSlot.getSlotDate() != null && newSlot.getStartTime() != null) {
                    lessonTime = LocalDateTime.of(newSlot.getSlotDate(), newSlot.getStartTime());
                }
                courseOrderMapper.update(null,
                        Wrappers.<CourseOrder>update()
                                .eq("id", booking.getCourseOrderId())
                                .eq("user_id", userId)
                                .eq("status", SystemConstants.ORDER_STATUS_BOOKED)
                                .set("slot_id", newSlotId)
                                .set("lesson_time", lessonTime)
                                .set("update_time", LocalDateTime.now()));
            }

            return Result.ok(booking);
        } finally {
            lock2.unlock();
            lock1.unlock();
        }
    }
}
