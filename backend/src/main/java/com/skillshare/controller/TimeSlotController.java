package com.skillshare.controller;

import cn.hutool.core.util.StrUtil;
import com.skillshare.dto.Result;
import com.skillshare.entity.TimeSlot;
import com.skillshare.entity.Talent;
import com.skillshare.service.ITalentService;
import com.skillshare.service.ITimeSlotService;
import com.skillshare.utils.UserHolder;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.List;

/**
 * 可预约时段：查询可约时段（给小程序选时间用）+ 导师侧创建/开关时段
 */
@RestController
@RequestMapping("/time-slot")
public class TimeSlotController {

    @Resource
    private ITimeSlotService timeSlotService;

    @Resource
    private ITalentService talentService;

    /**
     * 查询导师某天的可预约时段（公开接口）
     */
    @GetMapping("/available")
    public Result available(@RequestParam("talentId") Long talentId,
                            @RequestParam("date") String date) {
        if (talentId == null) {
            return Result.fail("缺少 talentId");
        }
        if (StrUtil.isBlank(date)) {
            return Result.fail("缺少 date");
        }
        LocalDate d;
        try {
            d = LocalDate.parse(date);
        } catch (Exception e) {
            return Result.fail("date 格式错误，期望 YYYY-MM-DD");
        }
        List<TimeSlot> slots = timeSlotService.queryAvailableSlots(talentId, d);
        return Result.ok(slots);
    }

    /**
     * 导师创建时段（需要登录）
     * 说明：如果 body 未传 talentId，则默认使用当前用户绑定的导师身份。
     */
    @PostMapping
    public Result create(@RequestBody TimeSlot slot) {
        if (slot == null) {
            return Result.fail("请求体不能为空");
        }
        Long userId = UserHolder.getUser().getId();
        Talent me = talentService.query().eq("user_id", userId).one();
        if (me == null) {
            return Result.fail("当前用户不是导师，无法创建时段");
        }
        if (slot.getTalentId() == null) {
            slot.setTalentId(me.getId());
        } else if (!slot.getTalentId().equals(me.getId())) {
            return Result.fail("无权为其它导师创建时段");
        }
        if (slot.getSlotDate() == null || slot.getStartTime() == null || slot.getEndTime() == null) {
            return Result.fail("缺少 slotDate/startTime/endTime");
        }
        if (slot.getCapacity() == null || slot.getCapacity() <= 0) {
            return Result.fail("capacity 必须大于0");
        }
        if (slot.getBooked() == null) {
            slot.setBooked(0);
        }
        if (slot.getStatus() == null) {
            slot.setStatus(1);
        }
        boolean ok = timeSlotService.createSlot(slot);
        return ok ? Result.ok(slot.getId()) : Result.fail("创建时段失败");
    }

    /**
     * 导师开关时段（需要登录）
     */
    @PutMapping("/{id}/status")
    public Result updateStatus(@PathVariable("id") Long slotId, @RequestParam("status") Integer status) {
        if (slotId == null) {
            return Result.fail("缺少时段id");
        }
        if (status == null) {
            return Result.fail("缺少 status");
        }
        Long userId = UserHolder.getUser().getId();
        Talent me = talentService.query().eq("user_id", userId).one();
        if (me == null) {
            return Result.fail("当前用户不是导师，无法操作时段");
        }
        TimeSlot slot = timeSlotService.getById(slotId);
        if (slot == null) {
            return Result.fail("时段不存在");
        }
        if (!me.getId().equals(slot.getTalentId())) {
            return Result.fail("无权操作该时段");
        }
        boolean ok = timeSlotService.updateSlotStatus(slotId, status);
        return ok ? Result.ok() : Result.fail("更新失败");
    }
}

