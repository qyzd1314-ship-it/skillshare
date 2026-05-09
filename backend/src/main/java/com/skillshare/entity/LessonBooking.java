package com.skillshare.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 课程预约
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("tb_lesson_booking")
public class LessonBooking implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 学员用户id
     */
    private Long userId;

    /**
     * 导师id
     */
    private Long talentId;

    /**
     * 预约时段id
     */
    private Long slotId;

    /**
     * 关联课程订单id
     */
    private Long courseOrderId;

    /**
     * 预约状态 0-待上课 1-授课中 2-已完成 3-已取消
     */
    private Integer status;

    /**
     * 核销码
     */
    private String redeemCode;

    /**
     * 线上课程房间号（线上课使用）
     */
    private String roomId;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 实际上课时间
     */
    private LocalDateTime lessonTime;

    /**
     * 完成/核销时间
     */
    private LocalDateTime completeTime;

}
