package com.huake.erp.business.util;

import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.util.RedisKeyCacheUtil;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.TimeUnit;

/**
 * 电商出库单操作锁工具类
 *
 * @author 杨海生
 * @since 2026-04-23
 */
public final class BizEcommerceOutboundSubmitUtil {

    private static final String OUTBOUND_OPERATE_LOCK_KEY = RedisKeyCacheUtil.PREFIX + "ecommerce:outbound:submit:%s";

    private BizEcommerceOutboundSubmitUtil() {
    }

    /**
     * 获取操作锁 key
     *
     * @param billId 出库单ID
     * @return 锁 key
     */
    public static String getLockKey(Long billId) {
        return String.format(OUTBOUND_OPERATE_LOCK_KEY, billId);
    }

    /**
     * 获取操作锁
     *
     * @param billId 出库单ID
     * @return 是否获取成功
     */
    public static boolean getLock(Long billId) {
        return RedissonUtil.tryLock(getLockKey(billId), 1, TimeUnit.SECONDS);
    }

    /**
     * 获取操作锁
     *
     * @param billId 出库单ID
     * @return 是否获取成功
     */
    public static boolean getOperateLock(Long billId) {
        return getLock(billId);
    }

    /**
     * 释放操作锁
     *
     * @param billId 出库单ID
     */
    public static void releaseLock(Long billId) {
        RedissonUtil.unlock(getLockKey(billId));
    }

    /**
     * 事务完成后释放操作锁
     *
     * @param billId 出库单ID
     */
    public static void releaseLockAfterTransaction(Long billId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            releaseLock(billId);
            return;
        }
        // 事务完成后再释放锁，避免同单据并发请求再次进入。
        TransactionSynchronizationManager.registerSynchronization(
                new AfterCompletionActionTransactionSynchronization(() -> releaseLock(billId)));
    }

    /**
     * 事务完成后释放操作锁
     *
     * @param billId 出库单ID
     */
    public static void releaseOperateLockAfterTransaction(Long billId) {
        releaseLockAfterTransaction(billId);
    }
}
