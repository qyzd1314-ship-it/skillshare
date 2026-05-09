package com.skillshare.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.skillshare.dto.BookingCreateDTO;
import com.skillshare.dto.Result;
import com.skillshare.entity.CourseOrder;
import com.skillshare.entity.IdempotencyRecord;
import com.skillshare.entity.LessonBooking;
import com.skillshare.entity.TimeSlot;
import com.skillshare.mapper.CourseOrderMapper;
import com.skillshare.mapper.IdempotencyRecordMapper;
import com.skillshare.mapper.LessonBookingMapper;
import com.skillshare.mapper.TimeSlotMapper;
import com.skillshare.utils.SystemConstants;
import cn.hutool.core.util.RandomUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.LocalDate;

/**
 * 独立 Bean，保证课程预约创建在事务内执行（含幂等登记与时段扣减）。
 */
@Service
public class LessonBookingCreationTransactional {

    @Resource
    private TimeSlotMapper timeSlotMapper;
    @Resource
    private IdempotencyRecordMapper idempotencyRecordMapper;
    @Resource
    private CourseOrderMapper courseOrderMapper;
    @Resource
    private LessonBookingMapper lessonBookingMapper;

    @Transactional(rollbackFor = Exception.class)
    public Result create(BookingCreateDTO dto, String idemKey, Long userId) {
        int claimed = idempotencyRecordMapper.insertIgnore(idemKey, SystemConstants.IDEM_BIZ_BOOKING_CREATE);
        if (claimed == 0) {
            IdempotencyRecord again = idempotencyRecordMapper.selectOne(
                    Wrappers.<IdempotencyRecord>query()
                            .eq("idem_key", idemKey)
                            .eq("biz_type", SystemConstants.IDEM_BIZ_BOOKING_CREATE));
            if (again != null && again.getRefId() != null) {
                LessonBooking b = lessonBookingMapper.selectById(again.getRefId());
                return b != null ? Result.ok(b) : Result.fail("幂等记录异常");
            }
            return Result.fail("请勿重复提交");
        }

        boolean slotConsumed = false;
        Long slotIdForRollback = null;
        try {
            if (dto.getVoucherOrderId() != null) {
                CourseOrder vo = courseOrderMapper.selectById(dto.getVoucherOrderId());
                if (vo == null || !vo.getUserId().equals(userId)) {
                    return Result.fail("课程订单无效或不属于当前用户");
                }
                if (vo.getStatus() == null || !vo.getStatus().equals(SystemConstants.ORDER_STATUS_PAID)) {
                    return Result.fail("订单未支付，无法预约");
                }
            }

            TimeSlot slot = timeSlotMapper.selectById(dto.getSlotId());
            if (slot == null) {
                return Result.fail("时段不存在");
            }
            if (slot.getSlotDate().isBefore(LocalDate.now())) {
                return Result.fail("时段已过期");
            }

            int rows = timeSlotMapper.update(null,
                    Wrappers.<TimeSlot>update()
                            .setSql("booked = booked + 1")
                            .eq("id", slot.getId())
                            .apply("booked < capacity"));
            if (rows != 1) {
                return Result.fail("时段已约满");
            }
            slotConsumed = true;
            slotIdForRollback = slot.getId();

            String code = RandomUtil.randomString(16);
            LessonBooking booking = new LessonBooking()
                    .setUserId(userId)
                    .setTalentId(slot.getTalentId())
                    .setSlotId(slot.getId())
                    .setCourseOrderId(dto.getVoucherOrderId())
                    .setStatus(SystemConstants.BOOKING_PENDING)
                    .setRedeemCode(code);
            lessonBookingMapper.insert(booking);

            // 预约创建成功后，将关联订单推进到“已预约”，并绑定 slotId / lessonTime
            if (dto.getVoucherOrderId() != null) {
                LocalDateTime lessonTime = null;
                if (slot.getSlotDate() != null && slot.getStartTime() != null) {
                    lessonTime = LocalDateTime.of(slot.getSlotDate(), slot.getStartTime());
                }
                courseOrderMapper.update(null,
                        Wrappers.<CourseOrder>update()
                                .eq("id", dto.getVoucherOrderId())
                                .eq("user_id", userId)
                                .set("status", SystemConstants.ORDER_STATUS_BOOKED)
                                .set("slot_id", slot.getId())
                                .set("lesson_time", lessonTime)
                                .set("update_time", LocalDateTime.now()));
            }

            idempotencyRecordMapper.update(null,
                    Wrappers.<IdempotencyRecord>update()
                            .eq("idem_key", idemKey)
                            .eq("biz_type", SystemConstants.IDEM_BIZ_BOOKING_CREATE)
                            .set("ref_id", booking.getId()));

            return Result.ok(booking);
        } finally {
            IdempotencyRecord rec = idempotencyRecordMapper.selectOne(
                    Wrappers.<IdempotencyRecord>query()
                            .eq("idem_key", idemKey)
                            .eq("biz_type", SystemConstants.IDEM_BIZ_BOOKING_CREATE));
            if (rec != null && rec.getRefId() == null) {
                if (slotConsumed && slotIdForRollback != null) {
                    timeSlotMapper.update(null,
                            Wrappers.<TimeSlot>update()
                                    .setSql("booked = booked - 1")
                                    .eq("id", slotIdForRollback)
                                    .gt("booked", 0));
                }
                idempotencyRecordMapper.deleteById(rec.getId());
            }
        }
    }
}
