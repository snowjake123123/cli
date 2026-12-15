package com.huake.erp.pm.service.wms;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.wms.common.OrderTransitCloseSagaService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.pm.dao.PmOutsourcingOrderMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.service.cancel.PmOutsourcingEntryCancelService;
import com.huake.erp.pm.service.cancel.PmOutsourcingIssueCancelService;
import com.huake.erp.pm.service.cancel.PmOutsourcingOutboundCancelService;
import com.huake.erp.pm.service.cancel.PmProductionEntryCancelService;
import com.huake.erp.pm.service.cancel.PmProductionRequisitionCancelService;
import com.huake.erp.pm.service.cancel.PmProductionReturnCancelService;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaExecutor;
import com.huake.erp.saga.SagaRegisterCommand;
import com.huake.erp.saga.SagaStepCommand;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.SagaTransactionSupport;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaCompensationPolicyEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import com.huake.erp.saga.enums.SagaInstanceStatusEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.InventoryRelationBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InventoryRelationRespDto;
import com.huake.erp.wms.api.dto.TransitBillInfoDto;
import com.huake.erp.wms.service.cancel.WmsEntryCancelService;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 生产、委外整链作废：按持久化子 Saga 成功事实分阶段登记，禁止提前冻结恢复量。
 *
 * @author kimi0614
 * @since 2026-11-03
 */
@Slf4j
@Service
public class MaterialOrderCancelService {

    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaStepService stepService;
    @Resource
    private SagaExecutor executor;
    @Resource
    private MaterialOrderCancelScopeService scopeService;
    @Resource
    private BizProductionOrderBaseMapper productionMapper;
    @Resource
    private PmOutsourcingOrderMapper outsourcingMapper;
    @Resource
    private PmProductionReturnCancelService returnCancelService;
    @Resource
    private PmProductionEntryCancelService productionEntryCancelService;
    @Resource
    private WmsEntryCancelService entryCancelService;
    @Resource
    private PmProductionRequisitionCancelService requisitionCancelService;
    @Resource
    private PmOutsourcingEntryCancelService outsourcingEntryCancelService;
    @Resource
    private PmOutsourcingIssueCancelService issueCancelService;
    @Resource
    private PmOutsourcingOutboundCancelService outboundCancelService;
    @Resource
    private ProductionInventoryReverseService productionReverseService;
    @Resource
    private OutsourcingInventoryReverseService outsourcingReverseService;
    @Resource
    private OrderTransitCloseSagaService transitCloseService;
    @Resource
    private WmsInvRemoteQueryService queryService;

    /**
     * 在原作废事务中冻结订单与下游，登记六阶段持久编排；单据终态延后至库存清理成功。
     *
     * @param orderId     原订单 ID
     * @param orderType   7 生产或112 委外
     * @param operateName 原作废操作名称
     * @throws ServiceException 原链仍有活动任务时阻断，不并发登记另一套逆向
     */
    @Transactional(rollbackFor = Exception.class)
    public void register(Long orderId, Integer orderType, String operateName) {
        log.info("物料整链作废登记开始，orderType={}，orderId={}", orderType, orderId);
        if (isActive(orderType, orderId)) {
            return;
        }
        MaterialOrderCancelContext context = new MaterialOrderCancelContext();
        context.setOrderId(orderId);
        context.setOrderType(orderType);
        context.setOperateName(operateName);
        context.setBills(scopeService.snapshot(orderId, orderType));
        // 1. 原链存在进行中的确认或逆向时不并发启动另一套作废。
        if (scopedSagas(context).stream().anyMatch(item -> item.getActiveBusinessKey() != null)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        freeze(context);
        // 2. 每个阶段先等待上阶段精确登记的子实例，再按恢复后的实时关系登记下一阶段。
        List<SagaStepCommand> steps = new ArrayList<>();
        for (int phase = 1; phase <= 6; phase++) {
            SagaStepCommand step = new SagaStepCommand();
            step.setStepNo(phase);
            step.setStepType(SagaStepTypeEnum.LOCAL.getValue());
            step.setDependsOnStepNo(phase == 1 ? null : phase - 1);
            step.setFactLevel(SagaFactLevelEnum.ERP_LOCAL.getValue());
            step.setCriticalFlag(1);
            step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
            step.setHandlerKey(MaterialOrderCancelSagaHandler.HANDLER_KEY);
            step.setHandlerPayload(JSON.toJSONString(context));
            steps.add(step);
        }
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.MATERIAL_CANCEL.getEventType());
        command.setBusinessType(orderType);
        command.setBusinessId(orderId);
        command.setRootBusinessId(orderId);
        command.setBusinessCode(production(context) ? productionMapper.selectById(orderId).getOrderCode()
                : outsourcingMapper.selectById(orderId).getBillCode());
        command.setSteps(steps);
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> executor.executeSaga(saga.getId()));
        log.info("物料整链作废已登记，sagaId={}，orderType={}，orderId={}", saga.getId(), orderType, orderId);
    }

    /**
     * 判断该订单是否由整链编排接管，旧子 Saga 收尾不得越级登记其他动作。
     *
     * @param orderType 订单类型
     * @param orderId   订单 ID
     * @return 是否存在活动整链编排
     */
    public boolean isActive(Integer orderType, Long orderId) {
        return activeOrderIds(orderType, List.of(orderId)).contains(orderId);
    }

    /**
     * 原流程解冻时批量排除尚在逆向中的订单，避免外层成功回调提前撤销编排冻结。
     *
     * @param orderType 订单类型
     * @param orderIds  本次候选订单
     * @return 尚未完成整链逆向的订单 ID
     */
    public Set<Long> activeOrderIds(Integer orderType, List<Long> orderIds) {
        if (orderIds.isEmpty()) {
            return Set.of();
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return sagaService.list(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getDeleteFlag, 0)
                .eq(SagaInstance::getOrgId, simpleUser.getOrgId()).eq(SagaInstance::getTenantId, simpleUser.getTenantId())
                .eq(SagaInstance::getBusinessType, orderType).in(SagaInstance::getBusinessId, orderIds)
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.MATERIAL_CANCEL.getEventType())
                .isNotNull(SagaInstance::getActiveBusinessKey)).stream().map(SagaInstance::getBusinessId).collect(Collectors.toSet());
    }

    /**
     * 在 SagaLocalStepRunner 的事务内推进，子实例 ID 与当前步骤成功结果原子落库。
     *
     * @param saga 整链编排实例
     * @param step 当前阶段
     * @throws ServiceException 前置子任务尚未成功、冻结范围变化或库存仍有残留
     */
    public void advance(SagaInstance saga, SagaStep step) {
        log.debug("物料作废阶段检查开始，sagaId={}，phase={}", saga.getId(), step.getStepNo());
        MaterialOrderCancelContext context = JSON.parseObject(step.getHandlerPayload(), MaterialOrderCancelContext.class);
        if (!Objects.equals(context.getOrderId(), saga.getBusinessId())
                || !Objects.equals(context.getOrderType(), saga.getBusinessType())) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_DEFINITION_INVALID);
        }
        // 1. 失败、已补偿、未知与不存在均不能当作成功；父实例不会等待自己。
        awaitChildren(saga, step);
        if (!scopeService.snapshot(context.getOrderId(), context.getOrderType()).equals(context.getBills())) {
            // 作废期间新增或删除了下游，不能在冻结范围外写库存或把它漏算为成功。
            throw new ServiceException(WmsErrorCode.WMS_BILL_STATUS_CHANGED, saga.getBusinessCode());
        }
        Set<Long> previousIds = scopedSagas(context).stream().map(SagaInstance::getId).collect(Collectors.toSet());
        List<Integer> types;
        String event = SagaBusinessEventTypeEnum.REVOKE.getEventType();
        // 2. 各登记动作和本地步骤成功在同一事务；失败回滚，不重复派生成功子任务。
        switch (step.getStepNo()) {
            case 1 -> {
                cancelInbound(context);
                types = List.of(BizSourceBillTypeEnum.ENTRY_SHEET.getValue(),
                        BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(),
                        BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue(),
                        BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue());
            }
            case 2 -> {
                if (production(context)) {
                    requisitionCancelService.doCancelOrder(Set.of(context.getOrderId()), BizOrderOperateTypeEnum.CANCEL);
                } else {
                    outboundCancelService.doCancelOrder(bills(context, BizSourceBillTypeEnum.OUTSOURCING_PACKING),
                            BizOrderOperateTypeEnum.CANCEL, context.getOperateName());
                }
                types = List.of(production(context) ? BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue()
                        : BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue());
            }
            case 3 -> {
                if (!production(context)) {
                    // 所有 SON 的库存和成本均已成功，此时才读取恢复的待发量并登记 SPL 撤拣。
                    issueCancelService.cancelAfterOutbound(Set.of(context.getOrderId()), context.getOperateName());
                }
                types = List.of(BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue());
            }
            case 4 -> {
                requireClearedInventory(context, false);
                boolean registered = production(context)
                        ? productionReverseService.registerCancelAllocationAndRelease(productionMapper.selectById(context.getOrderId()))
                        : outsourcingReverseService.registerCancelAllocationAndRelease(outsourcingMapper.selectById(context.getOrderId()));
                if (!registered) {
                    throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
                }
                types = List.of(context.getOrderType());
            }
            case 5 -> {
                closeTransit(context);
                types = List.of(context.getOrderType());
                event = SagaBusinessEventTypeEnum.TRANSIT_CLOSE.getEventType();
            }
            case 6 -> {
                finish(context);
                types = List.of();
            }
            default -> throw new ServiceException(WmsErrorCode.WMS_SAGA_DEFINITION_INVALID);
        }
        List<Long> children = registeredChildren(context, types, event, previousIds);
        step.setResultPayload(JSON.toJSONString(children));
        log.info("物料作废阶段已登记，sagaId={}，phase={}，childSagaIds={}", saga.getId(), step.getStepNo(), children);
    }

    /**
     * 精确等待前一阶段冻结的子实例，保留原步骤与原操作号恢复。
     */
    private void awaitChildren(SagaInstance parent, SagaStep step) {
        if (step.getStepNo() == 1) {
            return;
        }
        SagaStep previous = stepService.requireSucceededDependency(step);
        List<Long> ids = JSON.parseArray(previous.getResultPayload(), Long.class);
        if (ids == null || ids.contains(parent.getId())) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_DEFINITION_INVALID);
        }
        if (ids.isEmpty()) {
            return;
        }
        List<SagaInstance> children = sagaService.list(new LambdaQueryWrapper<SagaInstance>()
                .in(SagaInstance::getId, ids).eq(SagaInstance::getDeleteFlag, 0).eq(SagaInstance::getOrgId, parent.getOrgId())
                .eq(SagaInstance::getTenantId, parent.getTenantId()));
        if (children.size() != ids.size() || children.stream().anyMatch(child ->
                !SagaInstanceStatusEnum.COMPLETED.getValue().equals(child.getSagaStatus()))) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
    }

    /**
     * 仅捕获本事务新增或明确复用的活动子实例；无事实时不把旧失败轮次误绑为本轮依赖。
     */
    private List<Long> registeredChildren(MaterialOrderCancelContext context, List<Integer> types, String event,
                                          Set<Long> previousIds) {
        if (types.isEmpty()) {
            return List.of();
        }
        return scopedSagas(context).stream().filter(item -> types.contains(item.getBusinessType())
                        && event.equals(item.getBusinessEventType())
                        && (!previousIds.contains(item.getId()) || item.getActiveBusinessKey() != null))
                .map(SagaInstance::getId).sorted().toList();
    }

    /**
     * 按单据类型和身份双重过滤，避免将相同根单的父编排或其他线路当成子任务。
     */
    private List<SagaInstance> scopedSagas(MaterialOrderCancelContext context) {
        List<Long> ids = context.getBills().values().stream().flatMap(List::stream).distinct().toList();
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return sagaService.list(new LambdaQueryWrapper<SagaInstance>().in(SagaInstance::getBusinessId, ids)
                        .eq(SagaInstance::getDeleteFlag, 0)
                        .eq(SagaInstance::getOrgId, simpleUser.getOrgId()).eq(SagaInstance::getTenantId, simpleUser.getTenantId())).stream()
                .filter(item -> context.getBills().getOrDefault(item.getBusinessType(), List.of()).contains(item.getBusinessId()))
                .toList();
    }

    /**
     * 冻结父订单及既有下游，原单状态保留到各阶段按依赖完成。
     */
    private void freeze(MaterialOrderCancelContext context) {
        Set<Long> ids = Set.of(context.getOrderId());
        returnCancelService.freezeOrderWithBackward(ids);
        if (production(context)) {
            productionMapper.update(null, new LambdaUpdateWrapper<BizProductionOrderBase>()
                    .eq(BizProductionOrderBase::getId, context.getOrderId()).set(BizProductionOrderBase::getOrderFreezeStatus, true));
            productionEntryCancelService.freezeOrderWithBackward(ids);
            entryCancelService.freezeOrderWithBackward(ids);
            requisitionCancelService.freezeOrderWithBackward(ids);
        } else {
            outsourcingMapper.update(null, new LambdaUpdateWrapper<PmOutsourcingOrder>()
                    .eq(PmOutsourcingOrder::getOrderId, context.getOrderId()).set(PmOutsourcingOrder::getOrderFreezeStatus, true));
            outsourcingEntryCancelService.freezeOrderWithBackward(ids);
            issueCancelService.freezeOrderWithBackward(ids);
        }
    }

    /**
     * 退料与成品入库先逆向，完整成功包括各自的本地成本收尾。
     */
    private void cancelInbound(MaterialOrderCancelContext context) {
        Set<Long> ids = Set.of(context.getOrderId());
        returnCancelService.doCancelOrder(ids, List.of());
        if (production(context)) {
            productionEntryCancelService.doCancelOrder(ids, BizOrderOperateTypeEnum.CANCEL);
            entryCancelService.updateEntryCancel(ids, BizOrderOperateTypeEnum.CANCEL, context.getOperateName());
        } else {
            outsourcingEntryCancelService.doCancelOrder(ids, BizOrderOperateTypeEnum.CANCEL, List.of());
        }
    }

    /**
     * 占用释放成功后关闭未实存在途，继续等待在途关闭子实例成功。
     */
    private void closeTransit(MaterialOrderCancelContext context) {
        TransitBillInfoDto bill = new TransitBillInfoDto();
        bill.setTransitBillType(context.getOrderType());
        bill.setTransitBillId(context.getOrderId());
        Long orgId;
        if (production(context)) {
            BizProductionOrderBase order = productionMapper.selectById(context.getOrderId());
            bill.setTransitBillCode(order.getOrderCode());
            bill.setTransitBillCreatorId(order.getPreparedBy());
            orgId = order.getOrgId();
        } else {
            PmOutsourcingOrder order = outsourcingMapper.selectById(context.getOrderId());
            bill.setTransitBillCode(order.getBillCode());
            bill.setTransitBillCreatorId(order.getPreparedBy());
            orgId = order.getOrgId();
        }
        transitCloseService.registerTransitClose(List.of(bill), orgId, context.getOrderType(), context.getOrderId(),
                production(context) ? "ERP-PROD-TRANSIT-CLOSE-" : "ERP-OB-TRANSIT-CLOSE-");
    }

    /**
     * 库存、成本、在途全部成功后才将原订单置为作废。
     */
    private void finish(MaterialOrderCancelContext context) {
        requireClearedInventory(context, true);
        int rows = production(context)
                ? productionMapper.update(null, new LambdaUpdateWrapper<BizProductionOrderBase>()
                .eq(BizProductionOrderBase::getId, context.getOrderId())
                .eq(BizProductionOrderBase::getOrderFreezeStatus, true)
                .set(BizProductionOrderBase::getOrderFreezeStatus, false)
                .set(BizProductionOrderBase::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue()))
                : outsourcingMapper.update(null, new LambdaUpdateWrapper<PmOutsourcingOrder>()
                .eq(PmOutsourcingOrder::getOrderId, context.getOrderId())
                .eq(PmOutsourcingOrder::getOrderFreezeStatus, true)
                .set(PmOutsourcingOrder::getOrderFreezeStatus, false)
                .set(PmOutsourcingOrder::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        if (rows != 1) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_STATUS_CHANGED);
        }
        scopeService.clearCancelledFreezes(context);
    }

    /**
     * 撤拣遗漏或库存仍被引用时禁止越级清理/宣告完成，不能将空子任务集合等同于库存已归零。
     */
    private void requireClearedInventory(MaterialOrderCancelContext context, boolean released) {
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(context.getOrderType());
        bill.setBusinessBillId(context.getOrderId());
        if (production(context)) {
            BizProductionOrderBase order = productionMapper.selectById(context.getOrderId());
            bill.setBusinessBillCode(order.getOrderCode());
            bill.setBusinessBillCreatorId(order.getPreparedBy());
        } else {
            PmOutsourcingOrder order = outsourcingMapper.selectById(context.getOrderId());
            bill.setBusinessBillCode(order.getBillCode());
            bill.setBusinessBillCreatorId(order.getPreparedBy());
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        InventoryRelationBatchQueryReqDto request = new InventoryRelationBatchQueryReqDto();
        request.setOrgId(simpleUser.getOrgId());
        request.setSourceBills(List.of(bill));
        List<InventoryRelationRespDto> relations = queryService.relationBatchQuery(request);
        boolean remains = relations.stream().anyMatch(item -> positive(item.getPickedPendingQty())
                || positive(item.getOutboundQty()) || positive(item.getPickedQty())
                || released && (positive(item.getReservationQty()) || positive(item.getAllocatedQty())
                || positive(item.getUnallocatedQty()) || positive(item.getEffectiveAllocationQty()) || positive(item.getUnpickedQty())));
        if (remains) {
            log.warn("物料作废库存尚未清零，orderId={}，released={}", context.getOrderId(), released);
            throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
    }

    private boolean positive(BigDecimal quantity) {
        return quantity != null && quantity.signum() > 0;
    }

    private boolean production(MaterialOrderCancelContext context) {
        return Objects.equals(context.getOrderType(), BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
    }

    private List<Long> bills(MaterialOrderCancelContext context, BizSourceBillTypeEnum type) {
        return context.getBills().getOrDefault(type.getValue(), List.of());
    }
}
