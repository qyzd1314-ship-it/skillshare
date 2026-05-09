package com.skillshare.service;

import com.skillshare.dto.Result;
import com.skillshare.entity.Wallet;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 用户钱包账户 服务类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
public interface IWalletService extends IService<Wallet> {

    /**
     * 查询用户钱包余额
     * @param userId 用户id
     * @return 钱包信息
     */
    Result queryBalance(Long userId);

    /**
     * 用户充值
     * @param userId 用户id
     * @param amount 充值金额（分）
     * @return 充值结果
     */
    Result recharge(Long userId, Long amount);

    /**
     * 消费扣款
     * @param userId 用户id
     * @param amount 消费金额（分）
     * @param relatedOrderId 关联订单id
     * @return 扣款结果
     */
    Result deduct(Long userId, Long amount, Long relatedOrderId);

    /**
     * 收入入账
     * @param userId 用户id
     * @param amount 收入金额（分）
     * @param relatedOrderId 关联订单id
     * @return 入账结果
     */
    Result income(Long userId, Long amount, Long relatedOrderId);

    /**
     * 申请提现
     * @param userId 用户id
     * @param amount 提现金额（分）
     * @return 提现结果
     */
    Result withdraw(Long userId, Long amount);

    /**
     * 退款入账（将资金退回到用户钱包）
     */
    Result refundIn(Long userId, Long amount, Long relatedOrderId, String remark);

    /**
     * 退款扣回（从用户钱包扣回资金，通常用于导师收入冲正）
     */
    Result refundOut(Long userId, Long amount, Long relatedOrderId, String remark);
}
