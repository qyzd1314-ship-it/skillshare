package com.skillshare.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.skillshare.dto.Result;
import com.skillshare.entity.Transaction;
import com.skillshare.mapper.TransactionMapper;
import com.skillshare.service.ITransactionService;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.skillshare.utils.SystemConstants.MAX_PAGE_SIZE;
import static com.skillshare.utils.SystemConstants.TRANSACTION_STATUS_PENDING;
import static com.skillshare.utils.SystemConstants.TRANSACTION_TYPE_WITHDRAW;

/**
 * <p>
 * 交易流水记录 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class TransactionServiceImpl extends ServiceImpl<TransactionMapper, Transaction> implements ITransactionService {

    @Override
    public Result queryTransactionList(Long userId, Integer current, Integer type, Integer status) {
        Page<Transaction> page = query()
                .eq("user_id", userId)
                .eq(type != null, "type", type)
                .eq(status != null, "status", status)
                .orderByDesc("create_time")
                .page(new Page<>(current, MAX_PAGE_SIZE));
        List<Transaction> records = page.getRecords();
        return Result.ok(records, page.getTotal());
    }

    @Override
    public Result queryTransactionSummary(Long userId) {
        Integer pendingWithdrawCount = query()
                .eq("user_id", userId)
                .eq("type", TRANSACTION_TYPE_WITHDRAW)
                .eq("status", TRANSACTION_STATUS_PENDING)
                .count();

        Long pendingWithdrawAmount = lambdaQuery()
                .select(Transaction::getAmount)
                .eq(Transaction::getUserId, userId)
                .eq(Transaction::getType, TRANSACTION_TYPE_WITHDRAW)
                .eq(Transaction::getStatus, TRANSACTION_STATUS_PENDING)
                .list()
                .stream()
                .map(Transaction::getAmount)
                .filter(amount -> amount != null && amount > 0)
                .reduce(0L, Long::sum);

        Map<String, Object> summary = new HashMap<>(4);
        summary.put("pendingWithdrawCount", pendingWithdrawCount == null ? 0L : pendingWithdrawCount.longValue());
        summary.put("pendingWithdrawAmount", pendingWithdrawAmount);
        return Result.ok(summary);
    }
}
