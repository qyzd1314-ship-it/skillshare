package com.skillshare.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.skillshare.entity.TimeSlot;

import java.time.LocalDate;
import java.util.List;

/**
 * <p>
 * 可预约时段 服务类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
public interface ITimeSlotService extends IService<TimeSlot> {

    /**
     * 查询导师的可预约时段
     *
     * @param talentId 导师ID
     * @param date     日期
     * @return 时段列表
     */
    List<TimeSlot> queryAvailableSlots(Long talentId, LocalDate date);

    /**
     * 创建预约时段
     *
     * @param slot 时段信息
     * @return 是否成功
     */
    boolean createSlot(TimeSlot slot);

    /**
     * 更新时段状态
     *
     * @param slotId 时段ID
     * @param status 状态
     * @return 是否成功
     */
    boolean updateSlotStatus(Long slotId, Integer status);
}
