package com.huake.erp.wms.service;

import org.springframework.transaction.annotation.Transactional;
import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaExecutor;
import com.huake.erp.saga.SagaRegisterCommand;
import com.huake.erp.saga.SagaStepCommand;
import com.huake.erp.saga.SagaTransactionSupport;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaCompensationPolicyEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import com.huake.erp.wms.internal.model.InvoiceOutboundSagaContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 普通销售出库与 Saga 底座之间的适配服务。
 *
 * <p>普通仓动作 9 与直发动作 39 共用四阶段编排，分别绑定各自的出库子单并在同一根出运
 * 计划下并行推进。每个远程步骤冻结整单全部明细，出库关键节点成功后只重试成本结转、
 * 成本回写和 ERP 完成步骤。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class InvoiceOutboundSagaService {

    private static final Set<WmsActionTypeEnum> OUTBOUND_ACTIONS = Set.of(
            WmsActionTypeEnum.OUTBOUND, WmsActionTypeEnum.DIRECT_ALLOCATE_PICK_AND_OUTBOUND);

    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;

    @Resource
    private SagaCoordinatorService sagaService;

    @Resource
    private InvoiceOutboundQuantityRecordService quantityRecords;

    @Resource
    private ObjectProvider<SagaExecutor> sagaExecutorProvider;

    /**
     * 判断指定销售出库单是否已有未结束的出库任务。
     * 普通出库（动作9）与直发（动作39）可以属于同一出运计划，但对应不同出库单。按“出库单ID＋SHIP事件”检查重复登记，避免把其他出库单或分配、拣货任务误当成本次出库已登记。
     *
     * @param outboundBillId 销售出库单 ID
     * @return 该出库单是否已受理且尚未完成
     */
    public boolean isActive(Long outboundBillId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        long count = sagaService.count(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())
                .eq(SagaInstance::getBusinessId, outboundBillId)
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.SHIP.getEventType())
                .eq(SagaInstance::getOrgId, user.getOrgId())
                .isNotNull(SagaInstance::getActiveBusinessKey));
        return count > 0;
    }

    /**
     * 登记普通销售出库四阶段 Saga。
     *
     * @param outboundBillId 普通销售出库单 ID
     * @param businessCode 普通销售出库单编号
     * @param outboundAction 普通仓动作 9 或直发动作 39
     * @param outboundRequests 已固化的按销售订单拆分的出库请求（普通单 1 条，合并单 N 条线性串联）
     * @param context 已固化的成本和状态上下文
     */
    @Transactional(rollbackFor = Exception.class)
    public void register(Long outboundBillId, String businessCode, WmsActionTypeEnum outboundAction,
                         List<? extends WarehouseOperationReqDto<?>> outboundRequests,
                         InvoiceOutboundSagaContext context) {
        log.info("开始登记普通销售整单出库四阶段 Saga，outboundBillId={}，actionType={}，requestCount={}",
                outboundBillId, outboundAction == null ? null : outboundAction.getActionType(),
                outboundRequests == null ? 0 : outboundRequests.size());
        // 1. 校验动作和不可变请求，避免登记无法执行的远程步骤。
        if (!OUTBOUND_ACTIONS.contains(outboundAction) || CollUtil.isEmpty(outboundRequests) || context == null
                || context.getRootInvoiceId() == null
                || outboundRequests.stream().anyMatch(request -> request == null
                || request.getOperationId() == null)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_DEFINITION_INVALID);
        }
        saleQuantityGate.holdInvoices(List.of(context.getRootInvoiceId()));
        if (isActive(outboundBillId)) {
            log.info("普通销售整单出库已存在活动 Saga，幂等跳过登记，outboundBillId={}", outboundBillId);
            return;
        }
        // 2. 跨销售订单合并单按订单线性串联 N 个出库步骤后，接成本结转、成本回写和 ERP 完成步骤。
        context.setPerOutboundQuantity(quantityRecords.usePerOutbound(context));
        String contextJson = JSON.toJSONString(context);
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.SHIP.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        command.setBusinessId(outboundBillId);
        command.setRootBusinessId(context.getRootInvoiceId());
        command.setBusinessCode(businessCode);
        command.setOldStateJson(contextJson);
        List<SagaStepCommand> steps = new ArrayList<>();
        for (int index = 0; index < outboundRequests.size(); index++) {
            steps.add(outboundStep(outboundAction, outboundRequests.get(index), index + 1));
        }
        int costSettlementStepNo = steps.size() + 1;
        steps.add(costSettlementStep(contextJson, costSettlementStepNo));
        // WMS 动作 21 按单一原出库变动核验，逐出库操作一个同步步骤，线性串联
        int previousStepNo = costSettlementStepNo;
        for (WarehouseOperationReqDto<?> outboundRequest : outboundRequests) {
            int costSyncStepNo = previousStepNo + 1;
            steps.add(costSyncStep(outboundRequest, costSyncStepNo, previousStepNo));
            previousStepNo = costSyncStepNo;
        }
        steps.add(finishStep(contextJson, previousStepNo + 1, previousStepNo));
        command.setSteps(steps);
        SagaInstance saga = sagaService.register(command);
        // 3. 业务事务提交后才允许执行第一个 WMS 写步骤。
        SagaTransactionSupport.afterCommit(() -> sagaExecutorProvider.getObject().executeSaga(saga.getId()));
        log.info("普通销售出库四阶段 Saga 已登记，sagaId={}，outboundBillId={}，actionType={}，stepCount={}，firstOperationId={}",
                saga.getId(), outboundBillId, outboundAction.getActionType(), steps.size(),
                outboundRequests.get(0).getOperationId());
    }

    /**
     * 构造不可回滚的整单出库关键步骤（多请求时线性依赖前一步，保证按订单串行落库）。
     */
    private SagaStepCommand outboundStep(WmsActionTypeEnum action, WarehouseOperationReqDto<?> request, int stepNo) {
        SagaStepCommand step = baseStep(stepNo, SagaStepTypeEnum.REMOTE.getValue(),
                stepNo - 1 == 0 ? null : stepNo - 1, SagaCompensationPolicyEnum.NO_COMPENSATION.getValue());
        step.setCriticalFlag(1);
        // WMS明确拒绝普通出库或直发时，结束该失败任务并解除后续操作限制；出库单保持待出库，允许人工重新发起。
        step.setFailureHandlerKey(InvoiceOutboundFailureSagaHandler.HANDLER_KEY);
        step.setActionType(action.getActionType());
        step.setRequest(request);
        return step;
    }

    /**
     * 构造 ERP 成本结转步骤。
     */
    private SagaStepCommand costSettlementStep(String contextJson, int stepNo) {
        SagaStepCommand step = baseStep(stepNo, SagaStepTypeEnum.LOCAL.getValue(), stepNo - 1,
                SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(InvoiceOutboundCostSettlementSagaHandler.HANDLER_KEY);
        step.setHandlerPayload(contextJson);
        return step;
    }

    /**
     * 构造动作 21 成本同步步骤；完整正文由成本结转步骤在本地事务内绑定。
     */
    private SagaStepCommand costSyncStep(WarehouseOperationReqDto<?> outboundRequest, int stepNo,
                                         int dependsOnStepNo) {
        SagaStepCommand step = baseStep(stepNo, SagaStepTypeEnum.REMOTE.getValue(), dependsOnStepNo,
                SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setActionType(WmsActionTypeEnum.COST_SYNC.getActionType());
        step.setOperationId(outboundRequest.getOperationId() + "-COST-SYNC");
        return step;
    }

    /**
     * 构造普通销售出库单 ERP 完成步骤。
     */
    private SagaStepCommand finishStep(String contextJson, int stepNo, int dependsOnStepNo) {
        SagaStepCommand step = baseStep(stepNo, SagaStepTypeEnum.LOCAL.getValue(), dependsOnStepNo,
                SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(InvoiceOutboundFinishSagaHandler.HANDLER_KEY);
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
        if (SagaStepTypeEnum.REMOTE.getValue().equals(stepType)) {
            step.setExecutorKey(WmsSagaRouteEnum.ACTION.getValue());
            step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        }
        step.setDependsOnStepNo(dependsOnStepNo);
        step.setFailurePolicy(failurePolicy);
        return step;
    }
}
