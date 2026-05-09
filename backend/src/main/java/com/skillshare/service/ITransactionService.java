package com.skillshare.service;

import com.skillshare.dto.Result;
import com.skillshare.entity.Transaction;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 交易流水记录 服务类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
public interface ITransactionService extends IService<Transaction> {

    /**
     * 查询用户的交易流水
     * @param userId 用户id
     * @param current 页码
     * @return 交易流水列表
     */
    Result queryTransactionList(Long userId, Integer current, Integer type, Integer status);

    Result queryTransactionSummary(Long userId);
}
