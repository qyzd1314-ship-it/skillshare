package com.skillshare.controller;

import com.skillshare.dto.BookingCreateDTO;
import com.skillshare.dto.BookingRedeemDTO;
import com.skillshare.dto.BookingRescheduleDTO;
import com.skillshare.dto.Result;
import com.skillshare.service.ILessonBookingService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 课程预约：创建（幂等）、核销、我的列表
 */
@RestController
@RequestMapping("/lesson-booking")
public class LessonBookingController {

    @Resource
    private ILessonBookingService lessonBookingService;

    @PostMapping
    public Result create(@RequestBody BookingCreateDTO dto,
                         @RequestHeader("Idempotency-Key") String idempotencyKey) {
        return lessonBookingService.createBooking(dto, idempotencyKey);
    }

    @PostMapping("/{id}/redeem")
    public Result redeem(@PathVariable("id") Long bookingId, @RequestBody BookingRedeemDTO body) {
        return lessonBookingService.redeem(bookingId, body.getRedeemCode());
    }

    @GetMapping("/my")
    public Result myList() {
        return lessonBookingService.listMyBookings();
    }

    @PostMapping("/{id}/cancel")
    public Result cancel(@PathVariable("id") Long bookingId) {
        return lessonBookingService.cancel(bookingId);
    }

    @PostMapping("/{id}/reschedule")
    public Result reschedule(@PathVariable("id") Long bookingId, @RequestBody BookingRescheduleDTO body) {
        return lessonBookingService.reschedule(bookingId, body != null ? body.getNewSlotId() : null);
    }
}
