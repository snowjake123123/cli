package com.huake.erp.business.util;

import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RedisKeyCacheUtil;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * 供货计划单拆单——源单维度分布式锁
 * 供货计划单提交/撤回、出运计划单提交/撤回/变更、销售变更、出库数量回写
 * 均围绕同一源单（销售订单/售后单）聚合数据，统一按源单id加锁互斥，
 * 消除“提交与撤回并发导致出运计划单数据不一致”的时间差。
 * <p>
 * 事务感知：调用线程处于事务中时（如出库审核回写链路），锁的释放会延迟到事务完成后
 * （afterCompletion），避免“锁已释放、事务未提交，并发方拿到锁却读到旧数据”的窗口；
 * 无事务时（如提交/撤回的锁在事务外的包装方法）在业务执行结束后立即释放。
 * 内层重复获取同一线程已持有的锁依赖 Redisson 可重入语义，计数逐一配平。
 *
 * @author heyangyang
 * @since 2026-09-15
 */
@Slf4j
public final class BizSourceOrderLockUtil {

    /**
     * 源单维度操作锁 key
     */
    public static final String SOURCE_OPERATE_LOCK_KEY = RedisKeyCacheUtil.PREFIX + "supply:source:%d";

    /**
     * 等待时间（秒）
     */
    private static final int WAIT_SECONDS = 1;

    /**
     * 租期（秒）
     */
    private static final int LEASE_SECONDS = 60;

    private BizSourceOrderLockUtil() {
    }

    /**
     * 持有全部源单锁执行（多源单按id升序获取，防止死锁；异常时释放已获取的锁）
     *
     * @param sourceOrderIds 源单id集合
     * @param action         业务逻辑
     * @return 业务返回值
     */
    public static <T> T executeWithSourceLocks(Collection<Long> sourceOrderIds, Supplier<T> action) {
        List<Long> sortedIds = sourceOrderIds.stream().filter(Objects::nonNull).distinct().sorted().toList();
        List<String> acquiredLockKeys = new ArrayList<>(sortedIds.size());
        try {
            for (Long sourceOrderId : sortedIds) {
                String lockKey = String.format(SOURCE_OPERATE_LOCK_KEY, sourceOrderId);
                if (!RedissonUtil.tryLock(lockKey, WAIT_SECONDS, LEASE_SECONDS, TimeUnit.SECONDS)) {
                    log.warn("获取源单维度操作锁失败, sourceOrderId = {}", sourceOrderId);
                    throw new ServiceException(BusinessCenterErrorCode.BIZ_ORDER_LOCK_BE_EDITING);
                }
                acquiredLockKeys.add(lockKey);
            }
            return action.get();
        } finally {
            releaseSourceLocks(acquiredLockKeys);
        }
    }

    /**
     * 释放已获取的源单锁（逆序）：当前线程存在事务同步时延迟到事务完成后释放，
     * 保证“提交之后才放锁”；无事务同步时立即释放
     *
     * @param acquiredLockKeys 本次已获取的锁key
     */
    private static void releaseSourceLocks(List<String> acquiredLockKeys) {
        if (acquiredLockKeys.isEmpty()) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            List<String> keys = List.copyOf(acquiredLockKeys);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    unlockReverse(keys);
                }
            });
        } else {
            unlockReverse(acquiredLockKeys);
        }
    }

    /**
     * 逆序释放锁（与获取顺序对称）
     *
     * @param lockKeys 锁key
     */
    private static void unlockReverse(List<String> lockKeys) {
        for (int i = lockKeys.size() - 1; i >= 0; i--) {
            RedissonUtil.unlock(lockKeys.get(i));
        }
    }

    /**
     * 持有全部源单锁执行（无返回值）
     *
     * @param sourceOrderIds 源单id集合
     * @param action         业务逻辑
     */
    public static void executeWithSourceLocks(Collection<Long> sourceOrderIds, Runnable action) {
        executeWithSourceLocks(sourceOrderIds, () -> {
            action.run();
            return null;
        });
    }
}
