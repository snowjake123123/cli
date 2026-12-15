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
 * 普通出库单事务级操作锁服务。
 *
 * <p>提交、审批回调和 Saga 完成步骤共用同一单据维度锁，并在当前事务完成后释放，
 * 防止锁提前释放后并发请求覆盖已登记或正在完成的库存操作。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class WmsOutboundDeliveryLockService {

    private static final int WAIT_SECONDS = 1;
    private static final int LEASE_SECONDS = 300;

    /**
     * 获取出库单操作锁并在当前事务结束后释放。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @param billId 出库单 ID
     */
    public void acquire(Long tenantId, Long orgId, Long billId) {
        if (tenantId == null || orgId == null || billId == null
                || !TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new ServiceException(WmsErrorCode.WMS_INTERNAL_LOCK_PARAM_INVALID);
        }
        String key = RedisDataKeyEnum.WMS_OUT_BOUND_IS_OPERATING.getRealKey(tenantId, orgId, billId);
        if (!Boolean.TRUE.equals(RedissonUtil.tryLock(key, WAIT_SECONDS, LEASE_SECONDS, TimeUnit.SECONDS))) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_IS_BEING_OPERATED);
        }
        log.debug("已获取出库单事务锁，billId={}", billId);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                RedissonUtil.unlock(key);
                log.debug("已释放出库单事务锁，billId={}，transactionStatus={}", billId, status);
            }
        });
    }
}
