package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.BizProductionOrderBaseService;
import com.huake.erp.business.service.cancel.BizSupplyPlanCancelService;
import com.huake.erp.business.service.supply.BizSupplyPlanProductService;
import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.business.service.wms.SupplyPlanReservationSagaService;
import com.huake.erp.business.service.wms.common.OrderTransitCloseSagaService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.service.PmOutsourcingEntryService;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
import com.huake.erp.pm.service.PmProductionEntryService;
import com.huake.erp.pm.service.wms.PmEntryRemoteAdapterService;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaRecoveryService;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.SagaTransactionSupport;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaStepPhaseEnum;
import com.huake.erp.wms.api.dto.TransitBillInfoDto;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.service.inv.WmsInboundCostIntegrationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 入库冲销收尾 Saga 步骤处理器。
 *
 * <p>冲销入库（动作 4）与门禁提交（动作 19）成功后，按入库单类型分派收尾：
 * 采购入库清保护记录、源采购订单已作废/已关闭时补关冲销退回的在途，再按来源结转
 * 采购冲销成本；生产、委外入库委托各自适配层清保护记录、补关退回在途并结转冲销成本。
 * 本步骤失败只重试 ERP 收尾，不会再次发送冲销或门禁动作。</p>
 *
 * <p>收尾末位追加供货计划承诺收口（TX-157）：销售订单作废/关闭级联登记了入库冲销
 * Saga 时，作废事务不再直接登记承诺清零（动作 38，与冲销的补占释放操作同一批预留行，
 * 清零先到会使冲销被 51017 确定性拒绝），改由本收尾在该供货计划全部入库冲销终态后
 * 补登记；供货计划仍在执行（独立作废入库单）时不触发。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class EntryReverseFinishSagaHandler implements SagaStepHandler {

    /**
     * 入库冲销收尾步骤路由键。
     */
    public static final String HANDLER_KEY = "ENTRY_REVERSE_FINISH";

    @Resource
    private SagaStepService sagaStepService;

    @Resource
    private WmsEntryBaseService entryBaseService;

    @Resource
    private WmsEntryProductService entryProductService;

    @Resource
    private WmsInboundCostIntegrationService inboundCostIntegrationService;

    @Resource
    private PmEntryRemoteAdapterService pmEntryRemoteAdapterService;

    @Resource
    private BizPurchaseOrderService purchaseOrderService;

    @Resource
    private OrderTransitCloseSagaService orderTransitCloseSagaService;

    @Resource
    private BizProductionOrderBaseService productionOrderBaseService;

    @Resource
    private PmOutsourcingOrderService outsourcingOrderService;

    @Resource
    private PmProductionEntryService productionEntryService;

    @Resource
    private PmOutsourcingEntryService outsourcingEntryService;

    @Resource
    private BizSupplyPlanService supplyPlanService;

    @Resource
    private BizSupplyPlanCancelService bizSupplyPlanCancelService;

    @Resource
    private BizSupplyPlanProductService supplyPlanProductService;

    @Resource
    private SupplyPlanReservationSagaService supplyPlanReservationSagaService;

    @Resource
    private SagaCoordinatorService sagaService;

    @Resource
    private SagaRecoveryService sagaRecoveryService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 门禁提交成功后的 ERP 冲销收尾：清保护记录、补关退回在途、按类型结转冲销成本。
     *
     * @param saga Saga 实例
     * @param step 当前本地步骤，含冻结的入库单上下文
     */
    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        EntrySagaContext context = JSON.parseObject(step.getHandlerPayload(), EntrySagaContext.class);
        SagaStep reverseStep = findInboundReverseStep(saga.getId());
        if (reverseStep == null) {
            throw new IllegalStateException("入库冲销 Saga 缺少冲销步骤，entryId=" + context.getEntryId());
        }
        String operationId = reverseStep.getOperationId();
        if (Objects.equals(context.getEntryBillType(), BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue())) {
            pmEntryRemoteAdapterService.finishProductionReverse(context.getEntryId(), operationId);
        } else if (Objects.equals(context.getEntryBillType(),
                BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue())) {
            pmEntryRemoteAdapterService.finishOutsourcingReverse(context.getEntryId(), operationId);
        } else {
            finishPurchaseReverse(context, operationId);
        }
        settleTerminatedSupplyPlanCommitment(saga, context);
        log.info("入库冲销收尾 Saga 步骤已完成，sagaId={}，entryId={}，operationId={}",
                saga.getId(), context.getEntryId(), operationId);
    }

    /**
     * 按动作类型定位冲销入库（动作 4）步骤，取已落库的 operationId 作为收尾流水业务凭证。
     *
     * <p>不可用固定步骤号：存在前置等待步骤时冲销会整体位移，硬编码步骤号会取到动作 18 的
     * operationId，使逆向流水与正向入库确认错层（TX-161）。</p>
     *
     * @param sagaId 入库冲销 Saga 实例 ID
     * @return 已登记的冲销正向步骤，不存在返回 null
     */
    private SagaStep findInboundReverseStep(Long sagaId) {
        return sagaStepService.listBySagaInstanceId(sagaId).stream()
                .filter(item -> SagaStepPhaseEnum.FORWARD.getValue().equals(item.getStepPhase())
                        && WmsActionTypeEnum.INBOUND_REVERSE.getActionType().equals(item.getActionType()))
                .findFirst().orElse(null);
    }

    /**
     * 供货计划已终止（作废/关闭级联）且下游入库冲销全部终态后，补登记承诺清零（动作 38）。
     *
     * <p>作废/关闭事务在级联登记了入库冲销 Saga 时不直接登记清零（TX-157：清零与冲销的
     * 补占释放操作同一批预留行，清零先到会使冲销被 51017 确定性拒绝），清零由本收尾收口。
     * 供货计划仍在执行（独立作废入库单，非销售订单作废/关闭级联）时不触发，防止误清
     * 活跃承诺。兄弟冲销仍未终态时本次顺延，由最后完成的冲销收尾兜底；全部冲销成功后
     * 承诺已随补占释放自然清零，补登记仅兜底残余，失败留痕不阻断收尾。</p>
     *
     * @param saga 入库冲销 Saga 实例
     * @param context 入库冲销上下文
     */
    private void settleTerminatedSupplyPlanCommitment(SagaInstance saga, EntrySagaContext context) {
        try {
            BizSupplyPlanBase supplyPlan = resolveTerminatedSupplyPlan(context);
            if (supplyPlan == null) {
                return;
            }
            if (bizSupplyPlanCancelService.hasActiveEntryReverseSaga(supplyPlan, saga.getId())) {
                log.info("供货计划下游入库冲销未全部终态，承诺清零顺延至最后完成的冲销收尾，sagaId={}，planId={}",
                        saga.getId(), supplyPlan.getId());
                return;
            }
            List<SagaInstance> closings = sagaService.list(new LambdaQueryWrapper<SagaInstance>()
                    .eq(SagaInstance::getBusinessType, BizSourceBillTypeEnum.SUPPLY_PLAN.getValue())
                    .eq(SagaInstance::getBusinessId, supplyPlan.getId())
                    .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.REVOKE.getEventType())
                    .eq(SagaInstance::getOrgId, supplyPlan.getOrgId())
                    .isNotNull(SagaInstance::getActiveBusinessKey));
            if (!closings.isEmpty()) {
                // 本收尾运行在本地步骤事务（REQUIRES_NEW）内，同步重试清零 Saga 会把其
                // 租约领取并入本事务持有行锁到提交，清零 Saga 自己的本地步骤提交将撞锁
                // 等待超时回滚（TX-157⑧）；登记到提交后再重试，无事务时立即执行
                SagaTransactionSupport.afterCommit(() -> {
                    for (SagaInstance closing : closings) {
                        sagaRecoveryService.retryNow(closing.getId(), true);
                        log.info("入库冲销收尾已重试供货计划承诺清零 Saga，sagaId={}，planId={}，closingSagaId={}",
                                saga.getId(), supplyPlan.getId(), closing.getId());
                    }
                });
                return;
            }
            supplyPlanReservationSagaService.registerClose(supplyPlan,
                    supplyPlanProductService.listBySupplyPlanId(supplyPlan.getId()));
            log.info("入库冲销收尾已补登记供货计划承诺清零 Saga，sagaId={}，planId={}",
                    saga.getId(), supplyPlan.getId());
        } catch (Exception exception) {
            log.warn("入库冲销收尾补登记供货计划承诺清零失败，残余承诺可人工补登记，sagaId={}，entryId={}",
                    saga.getId(), context.getEntryId(), exception);
        }
    }

    /**
     * 按入库单来源链解析已终止的供货计划：入库单 → 源订单（采购/生产/委外）→ 供货计划。
     *
     * <p>源订单直接挂销售订单（无供货计划）或供货计划仍在执行（独立作废入库单）时返回
     * null，承诺不在本收尾收口。</p>
     *
     * @param context 入库冲销上下文
     * @return 已作废/已关闭的供货计划，未命中返回 null
     */
    private BizSupplyPlanBase resolveTerminatedSupplyPlan(EntrySagaContext context) {
        Long sourceBillId = resolveEntrySourceBillId(context);
        if (sourceBillId == null) {
            return null;
        }
        Long supplyPlanId;
        if (Objects.equals(context.getEntryBillType(), BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue())) {
            BizProductionOrderBase order = productionOrderBaseService.getById(sourceBillId);
            supplyPlanId = order == null ? null : order.getSourceOrderId();
        } else if (Objects.equals(context.getEntryBillType(),
                BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue())) {
            PmOutsourcingOrder order = outsourcingOrderService.getById(sourceBillId);
            supplyPlanId = order == null ? null : order.getSourceOrderId();
        } else {
            BizPurchaseOrderBase order = purchaseOrderService.getById(sourceBillId);
            supplyPlanId = order == null ? null : order.getSourceOrderId();
        }
        if (supplyPlanId == null) {
            return null;
        }
        BizSupplyPlanBase supplyPlan = supplyPlanService.getById(supplyPlanId);
        if (supplyPlan == null) {
            return null;
        }
        if (!BizOrderStatusEnum.CANCELLED.getValue().equals(supplyPlan.getStatus())
                && !BizOrderStatusEnum.CLOSED.getValue().equals(supplyPlan.getStatus())) {
            return null;
        }
        return supplyPlan;
    }

    /**
     * 按入库单类型取源订单 ID。
     *
     * @param context 入库冲销上下文
     * @return 源订单 ID，入库单或来源缺失返回 null
     */
    private Long resolveEntrySourceBillId(EntrySagaContext context) {
        if (Objects.equals(context.getEntryBillType(), BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue())) {
            PmProductionEntry entry = productionEntryService.getById(context.getEntryId());
            return entry == null ? null : entry.getSourceBillId();
        }
        if (Objects.equals(context.getEntryBillType(),
                BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue())) {
            PmOutsourcingEntry entry = outsourcingEntryService.getById(context.getEntryId());
            return entry == null ? null : entry.getSourceBillId();
        }
        WmsEntryBase entry = entryBaseService.getById(context.getEntryId());
        return entry == null ? null : entry.getSourceBillId();
    }

    /**
     * 采购入库冲销收尾：清保护记录；源采购订单已作废/已关闭时补关冲销退回的在途；结转采购冲销成本。
     */
    private void finishPurchaseReverse(EntrySagaContext context, String operationId) {
        WmsEntryBase entry = entryBaseService.getById(context.getEntryId());
        if (entry == null) {
            log.warn("入库冲销收尾时入库单不存在，entryId={}", context.getEntryId());
            return;
        }
        // 门禁已提交，清除保护操作号；条件更新保证重复执行幂等
        entryBaseService.clearWmsGuardPrepareOperationId(context.getEntryId());
        if (!Objects.equals(context.getSourceBillType(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            return;
        }
        // 先补关冲销退回的在途再结转成本：源订单已作废/已关闭时在途不应保留，
        // 且成本结转失败重试期间也不应让库存总量带着虚挂在途量
        closeVoidedSourceTransit(entry);
        List<WmsEntryProduct> products = entryProductService.getProductByOrderId(context.getEntryId());
        inboundCostIntegrationService.settlePurchaseReverse(entry, products, operationId);
    }

    /**
     * 源采购订单已作废/已关闭时，按母单维度补登记冲销退回在途的关闭 Saga（动作 13）。
     *
     * <p>采购订单作废/关闭事务内按当时 WMS 在途实况登记关闭，已全部收货的订单剩余量为 0
     * 会跳过登记；随后的冲销动作 4 又把货退回在途，不在此补关将永久遗留虚挂在途量。
     * 与作废事务内的关闭登记同键：采购在途按子单形成，关闭按母单维度整体登记；
     * 普通撤回入库单（源单仍在执行）不关闭在途，货仍应在途等待重新入库。</p>
     *
     * @param entry 采购入库单
     */
    private void closeVoidedSourceTransit(WmsEntryBase entry) {
        BizPurchaseOrderBase order = purchaseOrderService.getById(entry.getSourceBillId());
        if (order == null) {
            return;
        }
        // 仅源单已进入作废/关闭终态时才关闭在途；作废中/关闭中可能被驳回还原，在途应保留
        if (!BizOrderStatusEnum.CANCELLED.getValue().equals(order.getOrderStatus())
                && !BizOrderStatusEnum.CLOSED.getValue().equals(order.getOrderStatus())) {
            return;
        }
        Long masterId = order.getMasterOrderId() != null && order.getMasterOrderId() > 0
                ? order.getMasterOrderId() : order.getOrderId();
        List<BizPurchaseOrderBase> children = purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                .eq(BizPurchaseOrderBase::getMasterOrderId, masterId));
        if (CollUtil.isEmpty(children)) {
            children = List.of(order);
        }
        orderTransitCloseSagaService.registerTransitCloseAfterReverse(
                children.stream().map(this::toTransitBill).collect(Collectors.toList()),
                children.get(0).getOrgId(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), masterId,
                "ERP-PO-TRANSIT-CLOSE-VOID-");
    }

    /**
     * 采购订单转 WMS 在途单据身份。
     */
    private TransitBillInfoDto toTransitBill(BizPurchaseOrderBase order) {
        TransitBillInfoDto bill = new TransitBillInfoDto();
        bill.setTransitBillType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        bill.setTransitBillId(order.getOrderId());
        bill.setTransitBillCode(order.getOrderCode());
        bill.setTransitBillCreatorId(order.getPreparedBy());
        return bill;
    }
}
