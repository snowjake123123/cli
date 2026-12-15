package com.huake.erp.business.util;

import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.util.RedisKeyCacheUtil;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.TimeUnit;

/**
 * 电商订单提交工具类
 *
 * @author 杨海生
 * @since 2026-04-17
 */
public final class BizEcommerceOrderSubmitUtil {

    private static final String ORDER_SUBMIT_LOCK_KEY = RedisKeyCacheUtil.PREFIX + "ecommerce:order:submit:%s";

    private BizEcommerceOrderSubmitUtil() {
    }

    /**
     * 获取提交锁 key
     *
     * @param orderId 订单ID
     * @return 锁 key
     */
    public static String getLockKey(Long orderId) {
        return String.format(ORDER_SUBMIT_LOCK_KEY, orderId);
    }

    /**
     * 获取提交锁
     *
     * @param orderId 订单ID
     * @return 是否获取成功
     */
    public static boolean getLock(Long orderId) {
        return RedissonUtil.tryLock(getLockKey(orderId), 1, TimeUnit.SECONDS);
    }

    /**
     * 释放提交锁
     *
     * @param orderId 订单ID
     */
    public static void releaseLock(Long orderId) {
        RedissonUtil.unlock(getLockKey(orderId));
    }

    /**
     * 事务完成后释放提交锁
     *
     * @param orderId 订单ID
     */
    public static void releaseLockAfterTransaction(Long orderId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            releaseLock(orderId);
            return;
        }
        // 事务完成后再释放锁，避免提交前并发请求再次进入。
        TransactionSynchronizationManager.registerSynchronization(
                new AfterCompletionActionTransactionSynchronization(() -> releaseLock(orderId)));
    }
}
