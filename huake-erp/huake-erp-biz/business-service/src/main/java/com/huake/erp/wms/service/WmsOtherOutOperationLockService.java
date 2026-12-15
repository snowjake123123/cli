package com.huake.erp.wms.service;

import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.TimeUnit;

/**
 * 其它出库单事务级操作锁服务。
 *
 * <p>提交、审批回调和 Saga 完成步骤共用同一单据锁，避免状态快照与活动 Saga 检查之间发生竞态。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class WmsOtherOutOperationLockService {

    private static final int WAIT_SECONDS = 1;
    private static final int LEASE_SECONDS = 300;

    /**
     * 获取其它出库单锁，并在当前事务完成后释放。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @param otherId 其它出库单 ID
     */
    public void acquire(Long tenantId, Long orgId, Long otherId) {
        if (tenantId == null || orgId == null || otherId == null
                || !TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new ServiceException(WmsErrorCode.WMS_INTERNAL_LOCK_PARAM_INVALID);
        }
        String key = RedisDataKeyEnum.WMS_OTHER_OUT_IS_OPERATING.getRealKey(tenantId, orgId, otherId);
        if (!Boolean.TRUE.equals(RedissonUtil.tryLock(key, WAIT_SECONDS, LEASE_SECONDS, TimeUnit.SECONDS))) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_IS_BEING_OPERATED);
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                RedissonUtil.unlock(key);
                log.debug("已释放其它出库单事务锁，otherId={}，transactionStatus={}", otherId, status);
            }
        });
    }
}
