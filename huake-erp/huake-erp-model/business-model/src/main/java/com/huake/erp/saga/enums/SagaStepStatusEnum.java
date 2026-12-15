package com.huake.erp.saga.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Saga 步骤状态。
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Getter
@AllArgsConstructor
public enum SagaStepStatusEnum {

    /** 等待正向执行。 */
    READY(0),

    /** 已领取，执行结果尚未确定。 */
    PROCESSING(1),

    /** 正向步骤成功。 */
    SUCCEEDED(2),

    /** 结果未知或本地异常，等待退避重试。 */
    RETRY_WAIT(3),

    /** 等待补偿执行。 */
    COMPENSATION_READY(4),

    /** 补偿步骤成功。 */
    COMPENSATED(5),

    /** 稳定失败。 */
    FAILED(6),

    /** 需要人工或代码修复。 */
    REQUIRES_INTERVENTION(7),

    /** 远程结果未知，尚未确认是否产生业务事实。 */
    WAITING_RESULT(8),

    /** 结果与已知业务事实冲突。 */
    PARTIAL_OR_CONFLICT(9),

    /** 关键事实成功后的 ERP 修复步骤。 */
    CRITICAL_REPAIR_REQUIRED(10),

    /** 明确失败并完成失败收尾。 */
    FAILED_FINAL(11);

    private final Integer value;
}
