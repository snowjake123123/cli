package com.huake.erp.wms.service;

import com.huake.erp.saga.SagaAdminRetryResult;
import com.huake.erp.saga.SagaAdminExecuteResult;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.vo.resp.SagaAdminRetryResp;
import java.util.Collections;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * 管理端Saga推进结果转换，只输出既有管理响应契约。
 *
 * @author kimi0614
 * @since 2026-10-21
 */
@Component
public class SagaAdminRetryRespAssembler {

    /**
     * 组装强制重试响应。
     *
     * @param result 服务层结果
     * @return 响应
     */
    public SagaAdminRetryResp toResp(SagaAdminRetryResult result) {
        SagaAdminRetryResp resp = new SagaAdminRetryResp();
        resp.setResetStepCount(result.getResetStepCount());
        resp.setExecutions(result.getExecutions().stream().map(this::toExecution).collect(Collectors.toList()));
        return resp;
    }

    /**
     * 组装单实例推进结果。
     *
     * @param execution 服务层单实例结果
     * @return 单实例推进结果
     */
    private SagaAdminRetryResp.Execution toExecution(SagaAdminExecuteResult execution) {
        SagaAdminRetryResp.Execution item = new SagaAdminRetryResp.Execution();
        item.setSagaId(execution.getSagaId());
        item.setSagaStatus(execution.getSagaStatus());
        item.setErrorMessage(execution.getErrorMessage());
        item.setSteps(execution.getSteps() == null ? Collections.emptyList()
                : execution.getSteps().stream().map(this::toStep).collect(Collectors.toList()));
        return item;
    }

    /**
     * 组装步骤快照。
     *
     * @param step 步骤实体
     * @return 步骤快照
     */
    private SagaAdminRetryResp.Step toStep(SagaStep step) {
        SagaAdminRetryResp.Step item = new SagaAdminRetryResp.Step();
        item.setStepNo(step.getStepNo());
        item.setStepPhase(step.getStepPhase());
        item.setStepType(step.getStepType());
        item.setHandlerKey(step.getHandlerKey());
        item.setStepStatus(step.getStepStatus());
        item.setRetryCount(step.getRetryCount());
        item.setNextRetryAt(step.getNextRetryAt());
        item.setLastErrorCode(step.getLastErrorCode());
        item.setLastErrorMessage(step.getLastErrorMessage());
        item.setLastQueryErrorCode(step.getLastQueryErrorCode());
        item.setLastQueryErrorMessage(step.getLastQueryErrorMessage());
        return item;
    }
}
