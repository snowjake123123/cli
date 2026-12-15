package com.huake.erp.saga.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Saga 步骤执行位置。
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Getter
@AllArgsConstructor
public enum SagaStepTypeEnum {

    /**
     * 由 Saga 执行器调用参与服务的远程步骤。
     */
    REMOTE(1),

    /**
     * 由 ERP 在独立本地事务中执行的步骤。
     */
    LOCAL(2);

    private final Integer value;
}
