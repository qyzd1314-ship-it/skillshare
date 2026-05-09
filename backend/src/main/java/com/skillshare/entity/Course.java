package com.skillshare.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 课程/服务
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("tb_course")
public class Course implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 导师id
     */
    private Long talentId;

    /**
     * 课程标题
     */
    private String title;

    /**
     * 副标题
     */
    private String subTitle;

    /**
     * 课程类型 1-线上视频 2-线下约见
     */
    private Integer courseType;

    /**
     * 课程大纲/内容描述
     */
    private String content;

    /**
     * 课程时长（分钟）
     */
    private Integer duration;

    /**
     * 课程价格（分）
     */
    private Long price;

    /**
     * 原价（分）
     */
    private Long originalPrice;

    /**
     * 课程状态 0-下架 1-上架
     */
    private Integer status;

    /**
     * 库存（仅秒杀课程使用）
     */
    @TableField(exist = false)
    private Integer stock;

    /**
     * 秒杀开始时间
     */
    @TableField(exist = false)
    private LocalDateTime beginTime;

    /**
     * 秒杀结束时间
     */
    @TableField(exist = false)
    private LocalDateTime endTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;


}
