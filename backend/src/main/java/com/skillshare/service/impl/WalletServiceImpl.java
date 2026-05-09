package com.skillshare.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.skillshare.dto.Result;
import com.skillshare.entity.Transaction;
import com.skillshare.entity.Wallet;
import com.skillshare.mapper.WalletMapper;
import com.skillshare.service.ITransactionService;
import com.skillshare.service.IWalletService;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

import static com.skillshare.utils.SystemConstants.*;

/**
 * <p>
 * 用户钱包账户 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class WalletServiceImpl extends ServiceImpl<WalletMapper, Wallet> implements IWalletService {

    @Resource
    private RedissonClient redissonClient;

    @Resource
    private ITransactionService transactionService;

    @Override
    public Result queryBalance(Long userId) {
        Wallet wallet = getById(userId);
        if (wallet == null) {
            // 首次查询，创建钱包
            wallet = new Wallet();
            wallet.setUserId(userId);
            wallet.setBalance(0L);
            wallet.setFrozenAmount(0L);
            wallet.setTotalIncome(0L);
            wallet.setTotalExpend(0L);
            wallet.setCreateTime(LocalDateTime.now());
            wallet.setUpdateTime(LocalDateTime.now());
            save(wallet);
        }
        return Result.ok(wallet);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result recharge(Long userId, Long amount) {
        if (amount == null || amount <= 0) {
            return Result.fail("充值金额必须大于0");
        }

        RLock lock = redissonClient.getLock(LOCK_WALLET_KEY + userId);
        try {
            boolean isLock = lock.tryLock(10, TimeUnit.SECONDS);
            if (!isLock) {
                return Result.fail("系统繁忙，请稍后重试");
            }

            Wallet wallet = getById(userId);
            if (wallet == null) {
                wallet = new Wallet();
                wallet.setUserId(userId);
                wallet.setBalance(amount);
                wallet.setFrozenAmount(0L);
                wallet.setTotalIncome(0L);
                wallet.setTotalExpend(0L);
                wallet.setCreateTime(LocalDateTime.now());
                wallet.setUpdateTime(LocalDateTime.now());
                save(wallet);
            } else {
                wallet.setBalance(wallet.getBalance() + amount);
                wallet.setUpdateTime(LocalDateTime.now());
                updateById(wallet);
            }

            // 记录交易流水
            Transaction transaction = new Transaction();
            transaction.setUserId(userId);
            transaction.setType(TRANSACTION_TYPE_RECHARGE);
            transaction.setAmount(amount);
            transaction.setBalanceAfter(wallet.getBalance());
            transaction.setStatus(TRANSACTION_STATUS_SUCCESS);
            transaction.setRemark("用户充值");
            transaction.setCreateTime(LocalDateTime.now());
            transactionService.save(transaction);

            return Result.ok(wallet);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.fail("系统异常");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result deduct(Long userId, Long amount, Long relatedOrderId) {
        if (amount == null || amount <= 0) {
            return Result.fail("消费金额必须大于0");
        }

        RLock lock = redissonClient.getLock(LOCK_WALLET_KEY + userId);
        try {
            boolean isLock = lock.tryLock(10, TimeUnit.SECONDS);
            if (!isLock) {
                return Result.fail("系统繁忙，请稍后重试");
            }

            Wallet wallet = getById(userId);
            if (wallet == null || wallet.getBalance() < amount) {
                return Result.fail("余额不足");
            }

            wallet.setBalance(wallet.getBalance() - amount);
            wallet.setTotalExpend(wallet.getTotalExpend() + amount);
            wallet.setUpdateTime(LocalDateTime.now());
            updateById(wallet);

            // 记录交易流水
            Transaction transaction = new Transaction();
            transaction.setUserId(userId);
            transaction.setType(TRANSACTION_TYPE_EXPEND);
            transaction.setAmount(amount);
            transaction.setRelatedOrderId(relatedOrderId);
            transaction.setBalanceAfter(wallet.getBalance());
            transaction.setStatus(TRANSACTION_STATUS_SUCCESS);
            transaction.setRemark("课程消费");
            transaction.setCreateTime(LocalDateTime.now());
            transactionService.save(transaction);

            return Result.ok(wallet);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.fail("系统异常");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result income(Long userId, Long amount, Long relatedOrderId) {
        if (amount == null || amount <= 0) {
            return Result.fail("收入金额必须大于0");
        }

        RLock lock = redissonClient.getLock(LOCK_WALLET_KEY + userId);
        try {
            boolean isLock = lock.tryLock(10, TimeUnit.SECONDS);
            if (!isLock) {
                return Result.fail("系统繁忙，请稍后重试");
            }

            Wallet wallet = getById(userId);
            if (wallet == null) {
                wallet = new Wallet();
                wallet.setUserId(userId);
                wallet.setBalance(amount);
                wallet.setFrozenAmount(0L);
                wallet.setTotalIncome(amount);
                wallet.setTotalExpend(0L);
                wallet.setCreateTime(LocalDateTime.now());
                wallet.setUpdateTime(LocalDateTime.now());
                save(wallet);
            } else {
                wallet.setBalance(wallet.getBalance() + amount);
                wallet.setTotalIncome(wallet.getTotalIncome() + amount);
                wallet.setUpdateTime(LocalDateTime.now());
                updateById(wallet);
            }

            // 记录交易流水
            Transaction transaction = new Transaction();
            transaction.setUserId(userId);
            transaction.setType(TRANSACTION_TYPE_INCOME);
            transaction.setAmount(amount);
            transaction.setRelatedOrderId(relatedOrderId);
            transaction.setBalanceAfter(wallet.getBalance());
            transaction.setStatus(TRANSACTION_STATUS_SUCCESS);
            transaction.setRemark("课程收入");
            transaction.setCreateTime(LocalDateTime.now());
            transactionService.save(transaction);

            return Result.ok(wallet);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.fail("系统异常");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result withdraw(Long userId, Long amount) {
        if (amount == null || amount <= 0) {
            return Result.fail("提现金额必须大于0");
        }

        RLock lock = redissonClient.getLock(LOCK_WALLET_KEY + userId);
        try {
            boolean isLock = lock.tryLock(10, TimeUnit.SECONDS);
            if (!isLock) {
                return Result.fail("系统繁忙，请稍后重试");
            }

            Wallet wallet = getById(userId);
            if (wallet == null || wallet.getBalance() < amount) {
                return Result.fail("余额不足");
            }

            wallet.setBalance(wallet.getBalance() - amount);
            wallet.setUpdateTime(LocalDateTime.now());
            updateById(wallet);

            // 记录交易流水
            Transaction transaction = new Transaction();
            transaction.setUserId(userId);
            transaction.setType(TRANSACTION_TYPE_WITHDRAW);
            transaction.setAmount(amount);
            transaction.setBalanceAfter(wallet.getBalance());
            transaction.setStatus(TRANSACTION_STATUS_PENDING);
            transaction.setRemark("提现申请");
            transaction.setCreateTime(LocalDateTime.now());
            transactionService.save(transaction);

            return Result.ok(transaction);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.fail("系统异常");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result refundIn(Long userId, Long amount, Long relatedOrderId, String remark) {
        if (amount == null || amount <= 0) {
            return Result.fail("退款金额必须大于0");
        }

        RLock lock = redissonClient.getLock(LOCK_WALLET_KEY + userId);
        try {
            boolean isLock = lock.tryLock(10, TimeUnit.SECONDS);
            if (!isLock) {
                return Result.fail("系统繁忙，请稍后重试");
            }

            Wallet wallet = getById(userId);
            if (wallet == null) {
                wallet = new Wallet();
                wallet.setUserId(userId);
                wallet.setBalance(0L);
                wallet.setFrozenAmount(0L);
                wallet.setTotalIncome(0L);
                wallet.setTotalExpend(0L);
                wallet.setCreateTime(LocalDateTime.now());
                wallet.setUpdateTime(LocalDateTime.now());
                save(wallet);
            }

            wallet.setBalance(wallet.getBalance() + amount);
            wallet.setUpdateTime(LocalDateTime.now());
            updateById(wallet);

            Transaction transaction = new Transaction();
            transaction.setUserId(userId);
            transaction.setType(TRANSACTION_TYPE_REFUND);
            transaction.setAmount(amount);
            transaction.setRelatedOrderId(relatedOrderId);
            transaction.setBalanceAfter(wallet.getBalance());
            transaction.setStatus(TRANSACTION_STATUS_SUCCESS);
            transaction.setRemark(remark != null ? remark : "订单退款入账");
            transaction.setCreateTime(LocalDateTime.now());
            transactionService.save(transaction);

            return Result.ok(wallet);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.fail("系统异常");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result refundOut(Long userId, Long amount, Long relatedOrderId, String remark) {
        if (amount == null || amount <= 0) {
            return Result.fail("退款金额必须大于0");
        }

        RLock lock = redissonClient.getLock(LOCK_WALLET_KEY + userId);
        try {
            boolean isLock = lock.tryLock(10, TimeUnit.SECONDS);
            if (!isLock) {
                return Result.fail("系统繁忙，请稍后重试");
            }

            Wallet wallet = getById(userId);
            if (wallet == null || wallet.getBalance() < amount) {
                return Result.fail("余额不足，无法退款");
            }

            wallet.setBalance(wallet.getBalance() - amount);
            wallet.setUpdateTime(LocalDateTime.now());
            updateById(wallet);

            Transaction transaction = new Transaction();
            transaction.setUserId(userId);
            transaction.setType(TRANSACTION_TYPE_REFUND);
            transaction.setAmount(amount);
            transaction.setRelatedOrderId(relatedOrderId);
            transaction.setBalanceAfter(wallet.getBalance());
            transaction.setStatus(TRANSACTION_STATUS_SUCCESS);
            transaction.setRemark(remark != null ? remark : "退款扣回");
            transaction.setCreateTime(LocalDateTime.now());
            transactionService.save(transaction);

            return Result.ok(wallet);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.fail("系统异常");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }
}
