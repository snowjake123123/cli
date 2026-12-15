package com.huake.erp.wms.internal.model;

import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import java.util.List;

/**
 * 权限与组织校验后的在线作废恢复快照。
 *
 * @param saga 原实例
 * @param steps 原冻结步骤
 * @param remote 唯一动作40步骤
 * @param context 原作废范围
 * @author kimi0614
 * @since 2026-10-18
 */
public record InvoiceRevokeRecoveryState(SagaInstance saga, List<SagaStep> steps,
                                         SagaStep remote, InvoiceRevokeSagaContext context) {
}
