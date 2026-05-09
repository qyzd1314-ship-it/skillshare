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
 * 交易流水记录
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("tb_transaction")
public class Transaction implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 交易类型 1-充值 2-消费 3-收入 4-提现 5-退款
     */
    private Integer type;

    /**
     * 交易金额（分）
     */
    private Long amount;

    /**
     * 关联订单id
     */
    private Long relatedOrderId;

    /**
     * 交易后余额（分）
     */
    private Long balanceAfter;

    /**
     * 交易状态 0-处理中 1-成功 2-失败
     */
    private Integer status;

    /**
     * 交易备注
     */
    private String remark;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

}
