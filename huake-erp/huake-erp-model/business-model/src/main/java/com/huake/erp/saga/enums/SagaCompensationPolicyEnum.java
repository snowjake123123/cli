package com.huake.erp.saga.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Saga 步骤失败后的处理策略。
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Getter
@AllArgsConstructor
public enum SagaCompensationPolicyEnum {

    /**
     * 允许按逆序自动追加补偿步骤。
     */
    AUTO_COMPENSATE(1),

    /**
     * 只允许重试当前步骤。
     */
    RETRY_ONLY(2),

    /**
     * 不允许自动补偿，通常用于已经改变库存事实的关键步骤。
     */
    NO_COMPENSATION(3),

    /**
     * 立即转人工处理。
     */
    MANUAL(4);

    private final Integer value;
}
