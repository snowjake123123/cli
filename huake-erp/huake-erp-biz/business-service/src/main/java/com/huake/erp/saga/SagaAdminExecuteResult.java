package com.huake.erp.saga;

import com.huake.erp.saga.entity.SagaStep;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * Saga 管理端单实例强制重试结果快照。
 *
 * @author 杨海生
 * @since 2026-09-11
 */
@Getter
@Setter
public class SagaAdminExecuteResult {

    /** Saga 实例 ID。 */
    private Long sagaId;

    /** 推进后的实例状态。 */
    private Integer sagaStatus;

    /** 推进过程中的异常信息；正常推进时为空。 */
    private String errorMessage;

    /** 推进后的步骤快照。 */
    private List<SagaStep> steps;
}
