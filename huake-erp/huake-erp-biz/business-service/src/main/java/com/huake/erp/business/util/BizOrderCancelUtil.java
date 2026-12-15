package com.huake.erp.business.util;

import com.huake.erp.common.tools.util.RedisKeyCacheUtil;


/**
 * 订单作废工具类
 *
 * @author xiaokang
 * @since 2024-11-16
 */
public class BizOrderCancelUtil {


    private static final String CANCEL_FLOW_APPROVAL_LOCK_KEY = RedisKeyCacheUtil.PREFIX + "cancel:flow%s";
    private static final String CANCEL_FLOW_START_LOCK_KEY = RedisKeyCacheUtil.PREFIX + "cancel:flow%s";


    /**
     * 获取审批锁
     *
     * @param flowId 作废流程ID
     */
    public static String getApprovalLockKey(Long flowId) {
        return CANCEL_FLOW_APPROVAL_LOCK_KEY + flowId;
    }


    /**
     * 获取发起作废锁
     *
     * @param orderId 发起作废订单ID
     */
    public static String getStartLockKey(Long orderId) {
        return CANCEL_FLOW_START_LOCK_KEY + orderId;
    }
}
