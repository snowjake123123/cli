package com.huake.erp.wms.service;

import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.wms.entity.WmsPackingBase;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * 拣配包装单事务级操作锁服务。
 *
 * <p>编辑、提交和 Saga 完成步骤共用同一单据维度锁，并在当前事务完成后释放。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class WmsPackingOperationLockService {

    private static final int WAIT_SECONDS = 1;
    private static final int LEASE_SECONDS = 300;

    /**
     * 按单据 ID 顺序批量获取拣配包装单锁，避免批量来源变更与提交交叉执行。
     *
     * @param packingBases 待保护的拣配包装单
     */
    public void acquireAll(List<WmsPackingBase> packingBases) {
        if (packingBases == null || packingBases.isEmpty()) {
            return;
        }
        Map<Long, WmsPackingBase> packingById = packingBases.stream()
                .filter(base -> base != null && base.getPackingId() != null)
                .collect(Collectors.toMap(WmsPackingBase::getPackingId, Function.identity(),
                        (first, ignored) -> first));
        packingById.values().stream()
                .sorted(Comparator.comparing(WmsPackingBase::getPackingId))
                .forEach(base -> acquire(base.getTenantId(), base.getOrgId(), base.getPackingId()));
    }

    /**
     * 获取拣配包装单操作锁并在当前事务结束后释放。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @param packingId 拣配包装单 ID
     */
    public void acquire(Long tenantId, Long orgId, Long packingId) {
        if (tenantId == null || orgId == null || packingId == null
                || !TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new ServiceException(WmsErrorCode.WMS_INTERNAL_LOCK_PARAM_INVALID);
        }
        String key = RedisDataKeyEnum.WMS_PACKING_IS_OPERATING.getRealKey(tenantId, orgId, packingId);
        if (!Boolean.TRUE.equals(RedissonUtil.tryLock(key, WAIT_SECONDS, LEASE_SECONDS, TimeUnit.SECONDS))) {
            throw new ServiceException(WmsErrorCode.PACKING_IS_BEING_OPERATED);
        }
        log.debug("已获取拣配包装单事务锁，packingId={}", packingId);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                RedissonUtil.unlock(key);
                log.debug("已释放拣配包装单事务锁，packingId={}，transactionStatus={}", packingId, status);
            }
        });
    }

    /**
     * 在拣配包装单操作锁内执行非事务型业务调用。
     *
     * <p>用于手工换配等包含远程调用、不能绑定本地事务生命周期的入口。调用方在锁内
     * 重新读取并校验单据，方法返回或抛出异常后立即释放锁。</p>
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @param packingId 拣配包装单 ID
     * @param action 锁内业务动作
     * @param <T> 业务返回类型
     * @return 业务处理结果
     */
    public <T> T executeLocked(Long tenantId, Long orgId, Long packingId, Supplier<T> action) {
        if (tenantId == null || orgId == null || packingId == null || action == null) {
            throw new ServiceException(WmsErrorCode.WMS_INTERNAL_LOCK_PARAM_INVALID);
        }
        String key = RedisDataKeyEnum.WMS_PACKING_IS_OPERATING.getRealKey(tenantId, orgId, packingId);
        if (!Boolean.TRUE.equals(RedissonUtil.tryLock(key, WAIT_SECONDS, LEASE_SECONDS, TimeUnit.SECONDS))) {
            throw new ServiceException(WmsErrorCode.PACKING_IS_BEING_OPERATED);
        }
        try {
            return action.get();
        } finally {
            RedissonUtil.unlock(key);
        }
    }
}
