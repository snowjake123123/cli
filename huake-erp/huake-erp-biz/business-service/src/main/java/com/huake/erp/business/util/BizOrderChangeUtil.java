package com.huake.erp.business.util;

import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.util.RedisKeyCacheUtil;

import java.util.concurrent.TimeUnit;


/**
 * 订单变更工具类
 *
 * @author xiaokang
 * @since 2026-02-27
 */
public class BizOrderChangeUtil {


    private static final String CHANGE_START_LOCK_KEY = RedisKeyCacheUtil.PREFIX + "order:change:%s";


    /**
     * 获取发起变更订单锁key
     *
     * @param orderId 发起变更订单ID
     */
    public static String getLockKey(Long orderId) {
        return CHANGE_START_LOCK_KEY + orderId;
    }


    /**
     * 获取发起变更订单锁
     *
     * @param orderId 发起变更订单ID
     */
    public static boolean getLock(Long orderId) {
        String lockKey = BizOrderChangeUtil.getLockKey(orderId);
        return RedissonUtil.tryLock(lockKey, 1, 60, TimeUnit.SECONDS);
    }

    public static void releaseLock(Long orderId) {
        String lockKey = BizOrderChangeUtil.getLockKey(orderId);
        RedissonUtil.unlock(lockKey);
    }


    private static final String CHANGE_APPROVAL_LOCK_KEY = RedisKeyCacheUtil.PREFIX + "order:change:approval:%s";

    /**
     * 获取变更单审批锁 key
     *
     * @param changeOrderId 变更单ID
     * @return 锁 key
     */
    public static String getApprovalLockKey(Long changeOrderId) {
        return String.format(CHANGE_APPROVAL_LOCK_KEY, changeOrderId);
    }

    /**
     * 获取变更单审批锁
     *
     * @param changeOrderId 变更单ID
     * @return 是否获取成功
     */
    public static boolean getApprovalLock(Long changeOrderId) {
        return RedissonUtil.tryLock(getApprovalLockKey(changeOrderId), 1, 60, TimeUnit.SECONDS);
    }

    /**
     * 释放变更单审批锁
     *
     * @param changeOrderId 变更单ID
     */
    public static void releaseApprovalLock(Long changeOrderId) {
        RedissonUtil.unlock(getApprovalLockKey(changeOrderId));
    }
}
