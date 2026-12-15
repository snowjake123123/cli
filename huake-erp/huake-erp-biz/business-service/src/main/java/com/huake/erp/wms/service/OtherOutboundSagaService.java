package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.wms.api.dto.ReserveAllocatePickAndOutboundReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.entity.WmsOtherOutOrder;
import com.huake.erp.wms.entity.WmsOtherOutProduct;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.wms.dao.WmsOtherOutOrderMapper;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaCompensationPolicyEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.wms.internal.model.OtherOutboundSagaContext;
import com.huake.erp.saga.SagaExecutor;
import com.huake.erp.saga.SagaRegisterCommand;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaStepCommand;
import com.huake.erp.saga.SagaTransactionSupport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 其它出库的 Saga 技术适配服务。
 *
 * <p>占用、分配、拣货和出库已经由 WMS 动作 25 原子合并；ERP 只登记一个远程步骤，
 * 后续成本、动作 21 和单据完成按独立本地事务推进。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class OtherOutboundSagaService {

    private static final int COST_SYNC_STEP_NO = 3;

    @Resource
    private SagaCoordinatorService sagaService;

    @Resource
    private ObjectProvider<SagaExecutor> sagaExecutorProvider;
    @Resource
    private WmsOtherOutOperationLockService operationLockService;

    @Resource
    private WmsOtherOutOrderMapper wmsOtherOutOrderMapper;

    /**
     * 登记其它出库动作 25 的整单 Saga。
     *
     * @param order 其它出库单快照
     * @param products 产品和批次仓位快照
     * @param request 已冻结动作 25 请求
     */
    public void registerOutbound(WmsOtherOutOrder order, List<WmsOtherOutProduct> products,
                                 WarehouseOperationReqDto<ReserveAllocatePickAndOutboundReqDto> request) {
        if (order == null || order.getOtherId() == null || request == null
                || request.getOperationId() == null || products == null || products.isEmpty()) {
            throw new IllegalArgumentException("其它出库 Saga 上下文不完整");
        }
        if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue(), order.getOtherId())) {
            log.info("其它出库已存在活动 Saga，幂等跳过，otherId={}", order.getOtherId());
            return;
        }
        OtherOutboundSagaContext context = new OtherOutboundSagaContext();
        context.setOrder(order);
        context.setProducts(products);
        context.setOperationId(request.getOperationId());
        context.setOldBillStatus(order.getBillStatus());
        context.setOldFlowState(order.getFlowState());
        String contextJson = JSON.toJSONString(context);

        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.SHIP.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue());
        command.setBusinessId(order.getOtherId());
        command.setRootBusinessId(order.getOtherId());
        command.setBusinessCode(order.getBillCode());
        command.setOldStateJson(contextJson);
        command.setSteps(List.of(remoteStep(request), costStep(contextJson), costSyncStep(request),
                finishStep(contextJson)));
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> sagaExecutorProvider.getObject().executeSaga(saga.getId()));
        log.info("其它出库 Saga 已登记，sagaId={}，otherId={}，operationId={}", saga.getId(),
                order.getOtherId(), request.getOperationId());
    }

    /**
     * 动作 25、成本和动作 21 成功后 CAS 完成其它出库单。
     *
     * @param context 已冻结的业务上下文
     */
    public void complete(OtherOutboundSagaContext context) {
        if (context == null || context.getOrder() == null || context.getOrder().getOtherId() == null) {
            throw new IllegalArgumentException("其它出库完成上下文不完整");
        }
        WmsOtherOutOrder order = context.getOrder();
        operationLockService.acquire(order.getTenantId(), order.getOrgId(), order.getOtherId());
        WmsOtherOutOrder update = new WmsOtherOutOrder();
        update.setOtherId(order.getOtherId());
        update.setBillStatus(BizOrderStatusEnum.COMPLETED.getValue());
        update.setFlowState(BizCommonCheckUtils.stableApprovalStatus(order.getInstanceId()));
        update.setUpdateBy(order.getUpdateBy());
        update.setUpdateTime(new Date());
        int rows = updateByOldState(update, context.getOldBillStatus());
        if (rows == 0) {
            WmsOtherOutOrder current = wmsOtherOutOrderMapper.selectOrder(order.getOtherId());
            if (current != null && BizOrderStatusEnum.COMPLETED.getValue().equals(current.getBillStatus())) {
                return;
            }
            throw new IllegalStateException("其它出库单状态已变化");
        }
    }

    /**
     * 按 Saga 登记时的业务状态 CAS 完成出库单。
     *
     * <p>CAS 只比对 billStatus：审批引擎在 Saga 执行期间会合法推进 flowState（如 4 未提交/审批中
     * 变为 6 稳定态），冻结值比对会把正常流转误判为「状态已变化」导致完成步骤永远失败；
     * 与其他出库完成回调一致，幂等由 billStatus 条件加已完成短路兜底。</p>
     *
     * @param update 已填充目标状态的更新载体
     * @param oldBillStatus Saga 登记时冻结的业务状态
     * @return 影响行数
     */
    private int updateByOldState(WmsOtherOutOrder update, Integer oldBillStatus) {
        LambdaUpdateWrapper<WmsOtherOutOrder> wrapper = new LambdaUpdateWrapper<WmsOtherOutOrder>()
                        .set(WmsOtherOutOrder::getBillStatus, update.getBillStatus())
                        .set(WmsOtherOutOrder::getFlowState, update.getFlowState())
                        .set(WmsOtherOutOrder::getUpdateBy, update.getUpdateBy())
                        .set(WmsOtherOutOrder::getUpdateTime, update.getUpdateTime())
                        .eq(WmsOtherOutOrder::getOtherId, update.getOtherId())
                        .eq(WmsOtherOutOrder::getBillStatus, oldBillStatus);
        return wmsOtherOutOrderMapper.update(null, wrapper);
    }

    private SagaStepCommand remoteStep(
            WarehouseOperationReqDto<ReserveAllocatePickAndOutboundReqDto> request) {
        SagaStepCommand step = baseStep(1, SagaStepTypeEnum.REMOTE.getValue(), null,
                SagaCompensationPolicyEnum.NO_COMPENSATION.getValue());
        step.setCriticalFlag(1);
        step.setActionType(WmsActionTypeEnum.RESERVE_ALLOCATE_PICK_AND_OUTBOUND.getActionType());
        // 动作 25 被 WMS 明确拒绝时按业务失败终态关闭并释放门禁键，出库单保持原状态可人工重发。
        step.setFailureHandlerKey(OtherOutboundFailureSagaHandler.HANDLER_KEY);
        step.setRequest(request);
        return step;
    }

    private SagaStepCommand costStep(String contextJson) {
        SagaStepCommand step = baseStep(2, SagaStepTypeEnum.LOCAL.getValue(), 1,
                SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(OtherOutboundCostSagaHandler.HANDLER_KEY);
        step.setHandlerPayload(contextJson);
        return step;
    }

    private SagaStepCommand costSyncStep(
            WarehouseOperationReqDto<ReserveAllocatePickAndOutboundReqDto> request) {
        SagaStepCommand step = baseStep(COST_SYNC_STEP_NO, SagaStepTypeEnum.REMOTE.getValue(), 2,
                SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setActionType(WmsActionTypeEnum.COST_SYNC.getActionType());
        step.setOperationId(request.getOperationId() + "-COST-SYNC");
        return step;
    }

    private SagaStepCommand finishStep(String contextJson) {
        SagaStepCommand step = baseStep(4, SagaStepTypeEnum.LOCAL.getValue(), COST_SYNC_STEP_NO,
                SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(OtherOutboundFinishSagaHandler.HANDLER_KEY);
        step.setHandlerPayload(contextJson);
        return step;
    }

    private SagaStepCommand baseStep(int stepNo, int stepType, Integer dependsOnStepNo,
                                        int failurePolicy) {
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
