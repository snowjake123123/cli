package com.huake.erp.saga.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Saga 步骤所处阶段。
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Getter
@AllArgsConstructor
public enum SagaStepPhaseEnum {

    /** 业务正向推进。 */
    FORWARD(1),

    /** 对已成功正向步骤的显式补偿。 */
    COMPENSATION(2);

    private final Integer value;
}
