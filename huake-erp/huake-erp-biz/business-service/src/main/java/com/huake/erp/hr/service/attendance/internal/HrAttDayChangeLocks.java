package com.huake.erp.hr.service.attendance.internal;

import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.HrErrorCode;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 员工业务日节点、日结果变更的统一锁顺序与事务释放。
 *
 * @author lwk
 * @since 2026-10-15
 */
public final class HrAttDayChangeLocks {

    private HrAttDayChangeLocks() {
    }

    /**
     * 先取得节点锁，再取得日结果锁；失败不允许无锁降级。
     *
     * @param tenantId 租户ID
     * @param orgId 组织ID
     * @param userId 组织用户ID
     * @param date 业务日期
     * @return 按取得顺序排列的两把锁
     */
    public static List<String> acquire(Long tenantId, Long orgId, Long userId, Date date) {
        return acquire(tenantId, orgId, userId, date, false);
    }

    /**
     * 导入流程取得员工业务日锁，竞争失败时返回导入专用提示。
     *
     * @param tenantId 租户ID
     * @param orgId 组织ID
     * @param userId 组织用户ID
     * @param date 业务日期
     * @return 按取得顺序排列的两把锁
     */
    public static List<String> acquireForImport(Long tenantId, Long orgId, Long userId, Date date) {
        return acquire(tenantId, orgId, userId, date, true);
    }

    private static List<String> acquire(Long tenantId, Long orgId, Long userId, Date date, boolean importOperation) {
        String suffix = tenantId + ":" + orgId + ":" + userId + ":"
                + HrAttBusinessDate.text(HrAttBusinessDate.of(date));
        String nodes = "att:node-change:" + suffix;
        String result = "att:day-result-change:" + suffix;
        if (!RedissonUtil.tryLock(nodes, 5, TimeUnit.SECONDS)) {
            throw concurrentException(importOperation);
        }
        if (!RedissonUtil.tryLock(result, 5, TimeUnit.SECONDS)) {
            RedissonUtil.unlock(nodes);
            throw concurrentException(importOperation);
        }
        return List.of(nodes, result);
    }

    private static ServiceException concurrentException(boolean importOperation) {
        return new ServiceException(importOperation ? HrErrorCode.HR_ATT_IMPORT_CONCURRENT
                : HrErrorCode.HR_ATT_PUNCH_CONCURRENT);
    }

    /**
     * 事务完成后逆序释放；无事务时立即释放。
     *
     * @param keys 本次实际取得的两把锁
     */
    public static void release(List<String> keys) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    unlock(keys);
                }
            });
        } else {
            unlock(keys);
        }
    }

    private static void unlock(List<String> keys) {
        for (int index = keys.size() - 1; index >= 0; index--) {
            RedissonUtil.unlock(keys.get(index));
        }
    }
}
