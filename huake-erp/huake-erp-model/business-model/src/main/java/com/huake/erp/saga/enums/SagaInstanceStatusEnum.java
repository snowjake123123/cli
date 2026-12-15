package com.huake.erp.saga.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Saga 实例状态。
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Getter
@AllArgsConstructor
public enum SagaInstanceStatusEnum {

    /** 正向步骤执行中。 */
    FORWARD_RUNNING(0),

    /** 正在按显式补偿步骤逆序回滚。 */
    COMPENSATING(1),

    /** 已跨关键节点或无法安全自动补偿，等待代码修复并由原 Job 低频重试。 */
    REPAIR_REQUIRED(2),

    /** 全部正向步骤成功。 */
    COMPLETED(3),

    /** 全部要求执行的补偿步骤成功。 */
    COMPENSATED(4),

    /** 正向结果未知，等待参与服务查询或重试。 */
    UNKNOWN(5),

    /** 关键事实与后续业务状态存在冲突，必须人工修复。 */
    PARTIAL_OR_CONFLICT(6),

    /** 关键库存事实已成功，后续只允许恢复，不允许自动回滚。 */
    CRITICAL_REPAIR_REQUIRED(7),

    /** 明确失败且无需继续补偿。 */
    FAILED(8),

    /** 所有显式补偿步骤已完成。 */
    ROLLED_BACK(9);

    private final Integer value;

    /**
     * 判断实例是否结束。
     *
     * @param status 实例状态
     * @return 是否已经完成，不再自动调度
     */
    public static boolean isTerminal(Integer status) {
        return COMPLETED.value.equals(status) || COMPENSATED.value.equals(status)
                || FAILED.value.equals(status) || ROLLED_BACK.value.equals(status);
    }
}
