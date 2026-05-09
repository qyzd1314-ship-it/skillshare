package com.skillshare.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.skillshare.entity.TimeSlot;
import com.skillshare.mapper.TimeSlotMapper;
import com.skillshare.service.ITimeSlotService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * <p>
 * 可预约时段 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class TimeSlotServiceImpl extends ServiceImpl<TimeSlotMapper, TimeSlot> implements ITimeSlotService {

    @Override
    public List<TimeSlot> queryAvailableSlots(Long talentId, LocalDate date) {
        return query()
                .eq("talent_id", talentId)
                .eq("slot_date", date)
                .eq("status", 1)
                // 可约：booked < capacity
                .apply("booked < capacity")
                .list();
    }

    @Override
    public boolean createSlot(TimeSlot slot) {
        return save(slot);
    }

    @Override
    public boolean updateSlotStatus(Long slotId, Integer status) {
        return update()
                .set("status", status)
                .eq("id", slotId)
                .update();
    }
}
