package com.huake.erp.wms.util;

import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.util.RedisKeyCacheUtil;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.TimeUnit;

/**
 * 调拨单据操作锁工具类。
 *
 * @author 杨海生
 * @since 2026-08-11
 */
public final class WmsTransferOrderOperateLockUtil {

    private static final String LOCK_KEY = RedisKeyCacheUtil.PREFIX + "wms:transfer:%s:%s";

    private WmsTransferOrderOperateLockUtil() {
    }

    /**
     * 获取同一调拨单据的操作锁。
     *
     * @param orderType 单据类型
     * @param orderId   单据 ID
     * @return 是否获取成功
     */
    public static boolean lock(String orderType, Long orderId) {
        return RedissonUtil.tryLock(lockKey(orderType, orderId), 1, TimeUnit.SECONDS);
    }

    /**
     * 在事务完成后释放锁；当前无事务时立即释放。
     *
     * @param orderType 单据类型
     * @param orderId   单据 ID
     */
    public static void unlockAfterTransaction(String orderType, Long orderId) {
        String key = lockKey(orderType, orderId);
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            RedissonUtil.unlock(key);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                RedissonUtil.unlock(key);
            }
        });
    }

    private static String lockKey(String orderType, Long orderId) {
        return String.format(LOCK_KEY, orderType, orderId);
    }
}
