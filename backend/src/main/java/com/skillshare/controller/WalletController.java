package com.skillshare.controller;

import com.skillshare.dto.Result;
import com.skillshare.service.IWalletService;
import com.skillshare.utils.UserHolder;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * <p>
 * 用户钱包 前端控制器
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@RestController
@RequestMapping("/wallet")
public class WalletController {

    @Resource
    private IWalletService walletService;

    /**
     * 查询用户钱包余额
     * @return 钱包信息
     */
    @GetMapping("/balance")
    public Result queryBalance() {
        Long userId = UserHolder.getUser().getId();
        return walletService.queryBalance(userId);
    }

    /**
     * 用户充值
     * @param amount 充值金额（分）
     * @return 充值结果
     */
    @PostMapping("/recharge")
    public Result recharge(@RequestParam("amount") Long amount) {
        Long userId = UserHolder.getUser().getId();
        return walletService.recharge(userId, amount);
    }

    /**
     * 申请提现
     * @param amount 提现金额（分）
     * @return 提现结果
     */
    @PostMapping("/withdraw")
    public Result withdraw(@RequestParam("amount") Long amount) {
        Long userId = UserHolder.getUser().getId();
        return walletService.withdraw(userId, amount);
    }
}
