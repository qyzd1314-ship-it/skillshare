package com.skillshare.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.skillshare.dto.BookingCreateDTO;
import com.skillshare.dto.Result;
import com.skillshare.entity.LessonBooking;

public interface ILessonBookingService extends IService<LessonBooking> {

    Result createBooking(BookingCreateDTO dto, String idempotencyKey);

    Result redeem(Long bookingId, String redeemCode);

    Result listMyBookings();

    /**
     * 取消预约（释放时段名额，并将关联订单从“已预约”回退到“已支付”）
     */
    Result cancel(Long bookingId);

    /**
     * 改期（更换预约时段，原子释放旧时段并占用新时段）
     */
    Result reschedule(Long bookingId, Long newSlotId);
}
