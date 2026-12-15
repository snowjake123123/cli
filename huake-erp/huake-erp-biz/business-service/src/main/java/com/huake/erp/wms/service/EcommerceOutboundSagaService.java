package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaCompensationPolicyEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.wms.internal.model.EcommerceOutboundSagaContext;
import com.huake.erp.saga.SagaExecutor;
import com.huake.erp.saga.SagaRegisterCommand;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaStepCommand;
import com.huake.erp.saga.SagaTransactionSupport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 电商出库与通用 Saga 底座之间的适配服务。
 *
 * <p>本类只负责把已冻结的电商出库请求和业务上下文翻译为四个 Saga 步骤。
 * 电商出库业务服务无需感知步骤状态、租约、重试和恢复任务。</p>
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Slf4j
@Service
public class EcommerceOutboundSagaService {

    private static final int COST_SYNC_STEP_NO = 3;

    @Resource
    private SagaCoordinatorService sagaService;

    @Resource
    private ObjectProvider<SagaExecutor> sagaExecutorProvider;

    /**
     * 判断电商出库单是否已有活动 Saga。
     *
     * @param outboundBillId 电商出库单 ID
     * @return 是否已经受理且尚未完成
     */
    public boolean isActive(Long outboundBillId) {
        return sagaService.existsActiveSaga(
                BizSourceBillTypeEnum.ECOMMERCE_OUTBOUND_SHEET.getValue(), outboundBillId);
    }

    /**
     * 在当前单据事务内登记电商出库四步骤 Saga。
     *
     * @param outboundBillId 电商出库单 ID
     * @param businessCode 电商出库单编号
     * @param outboundRequest 已冻结的动作 14 请求
     * @param context 已冻结的成本结转与状态完成上下文
     */
    public void register(Long outboundBillId, String businessCode,
                         WarehouseOperationReqDto<PickAndOutboundConfirmReqDto> outboundRequest,
                         EcommerceOutboundSagaContext context) {
        if (isActive(outboundBillId)) {
            return;
        }
        String contextJson = JSON.toJSONString(context);
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.SHIP.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.ECOMMERCE_OUTBOUND_SHEET.getValue());
        command.setBusinessId(outboundBillId);
        command.setRootBusinessId(outboundBillId);
        command.setBusinessCode(businessCode);
        command.setOldStateJson(contextJson);
        command.setSteps(List.of(outboundStep(outboundRequest), costSettlementStep(contextJson),
                costSyncStep(outboundRequest), finishStep(contextJson)));
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> sagaExecutorProvider.getObject().executeSaga(saga.getId()));
        log.info("电商出库四步骤 Saga 已登记，sagaId={}，outboundBillId={}", saga.getId(), outboundBillId);
    }

    /**
     * 构造关键的 WMS 出库步骤。
     */
    private SagaStepCommand outboundStep(
            WarehouseOperationReqDto<PickAndOutboundConfirmReqDto> outboundRequest) {
        SagaStepCommand step = baseStep(1, SagaStepTypeEnum.REMOTE.getValue(), null,
                SagaCompensationPolicyEnum.NO_COMPENSATION.getValue());
        step.setCriticalFlag(1);
        step.setExecutorKey(WmsSagaRouteEnum.PICK_AND_OUTBOUND.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setActionType(WmsActionTypeEnum.PICK_AND_OUTBOUND.getActionType());
        // 动作 14 被 WMS 明确拒绝时按业务失败终态关闭并释放门禁键，出库单保持待出库可人工重发。
        step.setFailureHandlerKey(EcommerceOutboundFailureSagaHandler.HANDLER_KEY);
        step.setRequest(outboundRequest);
        return step;
    }

    /**
     * 构造 ERP 成本结转步骤。
     */
    private SagaStepCommand costSettlementStep(String contextJson) {
        SagaStepCommand step = baseStep(2, SagaStepTypeEnum.LOCAL.getValue(), 1,
                SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(EcommerceOutboundCostSettlementSagaHandler.HANDLER_KEY);
        step.setHandlerPayload(contextJson);
        return step;
    }

    /**
     * 构造 WMS 成本同步步骤；operationId 在首次登记时固定，请求正文由步骤 2 绑定。
     */
    private SagaStepCommand costSyncStep(
            WarehouseOperationReqDto<PickAndOutboundConfirmReqDto> outboundRequest) {
        SagaStepCommand step = baseStep(COST_SYNC_STEP_NO, SagaStepTypeEnum.REMOTE.getValue(), 2,
                SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setExecutorKey(WmsSagaRouteEnum.COST_SYNC.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setActionType(WmsActionTypeEnum.COST_SYNC.getActionType());
        step.setOperationId(outboundRequest.getOperationId() + "-COST-SYNC");
        return step;
    }

    /**
     * 构造 ERP 单据与来源订单状态完成步骤。
     */
    private SagaStepCommand finishStep(String contextJson) {
        SagaStepCommand step = baseStep(4, SagaStepTypeEnum.LOCAL.getValue(), COST_SYNC_STEP_NO,
                SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(EcommerceOutboundFinishSagaHandler.HANDLER_KEY);
        step.setHandlerPayload(contextJson);
        return step;
    }

    /**
     * 构造步骤公共字段。
     */
    private SagaStepCommand baseStep(int stepNo, int stepType, Integer dependsOnStepNo, int failurePolicy) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepNo);
        step.setStepType(stepType);
        step.setTargetService(SagaStepTypeEnum.REMOTE.getValue().equals(stepType)
                ? WmsSagaRouteEnum.TARGET_SERVICE.getValue() : null);
        step.setFactLevel(SagaStepTypeEnum.REMOTE.getValue().equals(stepType)
                ? SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue() : SagaFactLevelEnum.ERP_LOCAL.getValue());
        step.setDependsOnStepNo(dependsOnStepNo);
        step.setFailurePolicy(failurePolicy);
        return step;
    }
}
