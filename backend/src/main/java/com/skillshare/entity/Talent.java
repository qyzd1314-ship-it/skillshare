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
 * 技能达人/导师
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("tb_talent")
public class Talent implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 关联用户id
     */
    private Long userId;

    /**
     * 导师昵称/展示名称
     */
    private String name;

    /**
     * 真实姓名
     */
    private String realName;

    /**
     * 技能分类id
     */
    private Long typeId;

    /**
     * 导师头像/照片，多个以','隔开
     */
    private String images;

    /**
     * 所在城市区域
     */
    private String area;

    /**
     * 详细地址（线下授课地点）
     */
    private String address;

    /**
     * 经度
     */
    private Double x;

    /**
     * 纬度
     */
    private Double y;

    /**
     * 时薪（元/小时）
     */
    private Long hourlyRate;

    /**
     * 累计授课次数
     */
    private Integer totalLessons;

    /**
     * 累计学员评价数
     */
    private Integer comments;

    /**
     * 平均评分，1~5分，乘10保存，避免小数
     */
    private Integer score;

    /**
     * 平均评分（计算用，非数据库字段）
     */
    @TableField(exist = false)
    private Double avgRating;

    /**
     * 订单数量（计算用，非数据库字段）
     */
    @TableField(exist = false)
    private Integer orderCount;

    /**
     * 好评率（计算用，非数据库字段）
     */
    @TableField(exist = false)
    private Double goodRate;

    /**
     * 个人简介
     */
    private String intro;

    /**
     * 技能标签，JSON格式 ["Java", "面试辅导", "职业规划"]
     */
    private String skills;

    /**
     * 认证状态 0-未认证 1-审核中 2-已认证
     */
    private Integer verifyStatus;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 距离（用于地理位置查询，非数据库字段）
     */
    @TableField(exist = false)
    private Double distance;

}
