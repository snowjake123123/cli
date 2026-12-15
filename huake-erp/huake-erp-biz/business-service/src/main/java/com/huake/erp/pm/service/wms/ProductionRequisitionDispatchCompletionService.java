package com.huake.erp.pm.service.wms;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.pm.service.PmProductionRequisitionProcessService;
import com.huake.erp.wms.api.dto.CostResultSyncReqDto;
import com.huake.erp.wms.api.dto.CostResultSyncRespDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmRespDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.service.inv.WmsCostResultSyncService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 生产领料审核完成处理器：按前置步骤形态完成 ERP 状态收尾。
 *
 * <p>新四步链路（动作 14 -> 成本结转 -> 动作 21 -> 完成）只校验动作 21 回执后做状态 CAS
 * 和生产任务数量回写；存量两步链路（动作 14 -> 完成）仍内联完成成本结转、动作 21 直调和
 * 状态收尾，保证历史在途 Saga 可继续恢复。</p>
 *
 * @author 杨海生
 * @since 2026-08-22
 */
@Slf4j
@Service
public class ProductionRequisitionDispatchCompletionService implements SagaStepHandler {

    /**
     * 完成处理器路由键。
     */
    public static final String HANDLER_KEY = "PRODUCTION_REQUISITION_APPROVE";

    @Resource
    private PmProductionRequisitionProcessService processService;

    @Resource
    private SagaStepService sagaStepService;

    @Resource
    private WmsCostResultSyncService costResultSyncService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        ProductionRequisitionDispatchContext context = contextOf(step);
        SagaStep dependency = sagaStepService.requireSucceededDependency(step);
        if (WmsActionTypeEnum.COST_SYNC.getActionType().equals(dependency.getActionType())) {
            // 1. 新四步链路：动作 21 已成功，校验回执后只做 ERP 状态收尾。
            verifyCostSyncResponse(dependency);
            processService.finishApproved(context);
        } else {
            // 2. 存量两步链路：依赖动作 14，保留原内联成本结转与动作 21 直调语义。
            PickAndOutboundConfirmRespDto response = JSON.parseObject(
                    dependency.getResultPayload(), PickAndOutboundConfirmRespDto.class);
            processService.completeApproved(context, dependency.getOperationId(), response);
        }
        log.info("生产领料审核 Saga 步骤已完成，sagaId={}，requisitionId={}",
                saga.getId(), context.getRequisitionId());
    }

    /**
     * 解析登记事务固化的完成上下文。
     */
    private ProductionRequisitionDispatchContext contextOf(SagaStep step) {
        if (step.getHandlerPayload() == null) {
            throw new IllegalStateException("生产领料 Saga 步骤上下文缺失，stepId=" + step.getId());
        }
        return JSON.parseObject(step.getHandlerPayload(), ProductionRequisitionDispatchContext.class);
    }

    /**
     * 从固化报文还原动作 21 请求并校验成功回执一致性。
     */
    private void verifyCostSyncResponse(SagaStep costSyncStep) {
        if (costSyncStep.getRequestPayload() == null || costSyncStep.getResultPayload() == null) {
            throw new IllegalStateException("生产领料动作 21 报文或回执缺失，stepId=" + costSyncStep.getId());
        }
        WarehouseOperationReqDto<JSONObject> parsed = JSON.parseObject(
                costSyncStep.getRequestPayload(), WarehouseOperationReqDto.class);
        WarehouseOperationReqDto<CostResultSyncReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId(parsed.getOperationId());
        request.setOrgId(parsed.getOrgId());
        request.setEffectiveAt(parsed.getEffectiveAt());
        request.setData(parsed.getData().toJavaObject(CostResultSyncReqDto.class));
        CostResultSyncRespDto response = JSON.parseObject(
                costSyncStep.getResultPayload(), CostResultSyncRespDto.class);
        costResultSyncService.verifyResponse(request, response);
    }
}
