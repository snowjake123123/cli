package com.huake.erp.wms.service;

import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 出运计划来源级分布式锁服务。
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Service
public class WmsInvoiceSourceLockService {

    private static final int WAIT_SECONDS = 1;
    private static final int LEASE_SECONDS = 300;

    /**
     * 获取单个销售或售后来源锁，并在当前事务结束后释放。
     *
     * @param tenantId        租户 ID
     * @param orgId           组织 ID
     * @param sourceOrderType 来源单据类型
     * @param sourceOrderId   来源单据 ID
     */
    public void acquire(Long tenantId, Long orgId, Integer sourceOrderType, Long sourceOrderId) {
        acquireKeys(List.of(lockKey(tenantId, orgId, sourceOrderType, sourceOrderId)));
    }

    /**
     * 按稳定顺序获取多张子出运计划的全部来源锁，并在当前事务结束后释放。
     *
     * @param invoices 来源出运计划集合
     */
    public void acquire(Collection<WmsInvoiceBase> invoices) {
        List<String> keys = invoices.stream()
                .filter(Objects::nonNull)
                .map(invoice -> lockKey(invoice.getTenantId(), invoice.getOrgId(), invoice.getSourceOrderType(),
                        invoice.getSourceOrderId()))
                .distinct()
                .sorted(Comparator.naturalOrder())
                .toList();
        acquireKeys(keys);
    }

    private void acquireKeys(List<String> keys) {
        if (keys.isEmpty() || !TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new ServiceException(WmsErrorCode.WMS_INTERNAL_LOCK_PARAM_INVALID);
        }
        List<String> acquiredKeys = new ArrayList<>(keys.size());
        for (String key : keys) {
            if (!Boolean.TRUE.equals(RedissonUtil.tryLock(key, WAIT_SECONDS, LEASE_SECONDS, TimeUnit.SECONDS))) {
                release(acquiredKeys);
                throw new ServiceException(WmsErrorCode.E44476);
            }
            acquiredKeys.add(key);
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                release(acquiredKeys);
            }
        });
    }

    private String lockKey(Long tenantId, Long orgId, Integer sourceOrderType, Long sourceOrderId) {
        if (tenantId == null || orgId == null || sourceOrderType == null || sourceOrderId == null) {
            throw new ServiceException(WmsErrorCode.WMS_INTERNAL_LOCK_PARAM_INVALID);
        }
        return RedisDataKeyEnum.WMS_INVOICE_SOURCE_OPERATING.getRealKey(
                tenantId, orgId, sourceOrderType, sourceOrderId);
    }

    private void release(List<String> keys) {
        for (int index = keys.size() - 1; index >= 0; index--) {
            RedissonUtil.unlock(keys.get(index));
        }
    }
}
