package com.huake.erp.saga;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Saga 管理端强制重试汇总结果。
 *
 * @author 杨海生
 * @since 2026-09-11
 */
@Getter
@Setter
public class SagaAdminRetryResult {

    /** 被重置为立即到期的步骤数。 */
    private int resetStepCount;

    /** 逐实例推进结果。 */
    private List<SagaAdminExecuteResult> executions = new ArrayList<>();
}
