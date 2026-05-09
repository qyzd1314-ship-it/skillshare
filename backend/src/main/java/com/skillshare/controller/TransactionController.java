package com.skillshare.controller;

import com.skillshare.dto.Result;
import com.skillshare.service.ITransactionService;
import com.skillshare.utils.UserHolder;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * <p>
 * 交易流水 前端控制器
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@RestController
@RequestMapping("/transaction")
public class TransactionController {

    @Resource
    private ITransactionService transactionService;

    /**
     * 查询用户的交易流水
     * @param current 页码
     * @return 交易流水列表
     */
    @GetMapping("/list")
    public Result queryTransactionList(
            @RequestParam(value = "current", defaultValue = "1") Integer current,
            @RequestParam(value = "type", required = false) Integer type,
            @RequestParam(value = "status", required = false) Integer status) {
        Long userId = UserHolder.getUser().getId();
        return transactionService.queryTransactionList(userId, current, type, status);
    }

    @GetMapping("/summary")
    public Result queryTransactionSummary() {
        Long userId = UserHolder.getUser().getId();
        return transactionService.queryTransactionSummary(userId);
    }
}
