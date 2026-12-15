package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.BizProductionOrderBaseService;
import com.huake.erp.business.service.cancel.BizSupplyPlanCancelService;
import com.huake.erp.business.service.supply.BizSupplyPlanProductService;
import com.huake.erp.business.service.wms.SupplyPlanReservationSagaService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.service.PmOutsourcingEntryService;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
import com.huake.erp.pm.service.PmProductionEntryService;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaRecoveryService;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaTransactionSupport;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaInstanceStatusEnum;
import com.huake.erp.wms.dao.WmsInvoiceBaseMapper;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.internal.model.InvoiceRevokeSagaContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * 出运计划作废库存冲销最终完成处理器。
 *
 * <p>出库冲销（动作 40）把货退回库存后，作废级联登记的下游入库冲销 Saga 的 GUARD
 * 步骤（动作 18）才能锁定成功。两个 Saga 在作废事务提交后并发派发，入库冲销 GUARD
 * 首次执行时货往往尚未回库而失败退避。本处理器在出库冲销完成后按出运计划反查下游
 * 采购/生产/委外入库单，对仍在退避重试的入库冲销 Saga 在本收尾事务提交后立即串行
 * 强制重试，把闭环等待从退避周期缩短到秒级。</p>
 *
 * <p>拨快与承诺收口是尽力而为的优化：未发现活动 Saga（已成功或未登记）、出运计划
 * 已被物理删除或反查链路异常时仅记录日志并正常完成，入库冲销 Saga 依赖自身退避重试
 * 兜底自愈，不因拨快落空阻断收尾。供货计划与三类下游订单反查均使用含已作废/已关闭
 * 口径（级联事务早已翻状态，公用排除口径会恒查空，把采购入库链误判成纯库存出运而
 * 放行清零，TX-157）。</p>
 *
 * <p>拨快的入库冲销全部终态后，处理器追加收口供货计划承诺清零（动作 38）：出库冲销
 * 与取消分配会复活已被出库消耗的补占预留，作废级联并发的清零 Saga 若在中间态执行
 * 会静默落空（预留已被消耗、净出库未冲回，判定无残留）；终态事实下按原报文重试或
 * 补登记一次清零即可释放残留占用（动作 1）并转公共归属。清零先于入库冲销的补占释放
 * 到达会把预留清空，使冲销重试被 51017 确定性拒绝，故必须以入库冲销全部终态为前置
 * （TX-150）。</p>
 *
 * @author 杨海生
 * @since 2026-09-29
 */
@Slf4j
@Service
public class InvoiceCancelReverseFinishSagaHandler implements SagaStepHandler {

    /** 出运计划作废库存冲销完成步骤路由键。 */
    public static final String HANDLER_KEY = "INVOICE_CANCEL_REVERSE_FINISH";

    @Resource
    private WmsInvoiceBaseMapper invoiceBaseMapper;
    @Resource
    private BizSupplyPlanCancelService bizSupplyPlanCancelService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizProductionOrderBaseService productionOrderBaseService;
    @Resource
    private PmOutsourcingOrderService outsourcingOrderService;
    @Resource
    private WmsEntryBaseService wmsEntryBaseService;
    @Resource
    private PmProductionEntryService productionEntryService;
    @Resource
    private PmOutsourcingEntryService outsourcingEntryService;
    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaRecoveryService sagaRecoveryService;
    @Resource
    private SupplyPlanReservationSagaService supplyPlanReservationSagaService;
    @Resource
    private BizSupplyPlanProductService supplyPlanProductService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 在动作 40 和成本步骤成功后，拨快下游入库冲销 Saga 的退避重试，并在其全部终态后
     * 收口供货计划承诺清零。
     *
     * @param saga 所属 Saga 实例
     * @param step 当前本地步骤
     */
    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        InvoiceRevokeSagaContext context = JSON.parseObject(
                step.getHandlerPayload(), InvoiceRevokeSagaContext.class);
        try {
            expediteDownstreamEntryReverse(context);
        } catch (Exception exception) {
            // 拨快落空不影响冲销结果，退避重试兜底自愈，收尾保持幂等成功
            log.warn("出运计划作废冲销收尾拨快下游入库冲销失败，等待退避自愈，invoiceId={}",
                    context.getRootInvoiceId(), exception);
        }
        log.info("出运计划作废库存冲销最终步骤已完成，sagaId={}，invoiceId={}",
                saga.getId(), context.getRootInvoiceId());
    }

    /**
     * 按出运计划源销售订单反查下游采购/生产/委外入库单，登记提交后强制重试仍在退避的
     * 入库冲销 Saga；已全部终态时收口供货计划承诺，否则顺延至最后完成的冲销收尾兜底。
     *
     * <p>下游订单挂载口径与作废级联一致：有供货计划时三类订单挂供货计划，无供货计划时
     * 采购/生产直接挂销售订单（委外必经供货计划）。供货计划反查走含已作废口径——收尾
     * 执行时级联事务已把供货计划翻成已作废(5)，公用排除口径返回 null 会使锚点退化为
     * 销售订单 ID 而恒查空。</p>
     *
     * @param context 作废冲销上下文
     */
    private void expediteDownstreamEntryReverse(InvoiceRevokeSagaContext context) {
        WmsInvoiceBase invoice = invoiceBaseMapper.selectById(context.getRootInvoiceId());
        if (invoice == null) {
            // 供货计划撤回物理删除出运计划的场景，无源单可反查，跳过拨快
            log.info("出运计划已不存在，跳过下游入库冲销拨快，invoiceId={}", context.getRootInvoiceId());
            return;
        }
        BizSupplyPlanBase supplyPlan = bizSupplyPlanCancelService
                .getLatestSupplyPlanIncludeCancelled(invoice.getSourceOrderId());
        Long orderAnchorId = supplyPlan != null ? supplyPlan.getId() : invoice.getSourceOrderId();
        List<Long> purchaseIds = purchaseOrderService.getPurchaseBySourceOrderId(orderAnchorId).stream()
                .map(BizPurchaseOrderBase::getOrderId).toList();
        List<Long> productionIds = productionOrderBaseService.getProductionBySourceOrderId(orderAnchorId).stream()
                .map(BizProductionOrderBase::getId).toList();
        List<Long> outsourcingIds = supplyPlan == null ? List.of()
                : outsourcingOrderService.getOutsourcingBySourceOrderId(supplyPlan.getId()).stream()
                        .map(PmOutsourcingOrder::getOrderId).toList();
        List<Long> purchaseEntryIds = CollUtil.isEmpty(purchaseIds) ? List.of()
                : wmsEntryBaseService.list(new LambdaQueryWrapper<WmsEntryBase>()
                        .in(WmsEntryBase::getSourceBillId, purchaseIds)).stream()
                        .map(WmsEntryBase::getEntryId).toList();
        List<Long> productionEntryIds = CollUtil.isEmpty(productionIds) ? List.of()
                : productionEntryService.list(new LambdaQueryWrapper<PmProductionEntry>()
                        .in(PmProductionEntry::getSourceBillId, productionIds)).stream()
                        .map(PmProductionEntry::getEntryId).toList();
        List<Long> outsourcingEntryIds = CollUtil.isEmpty(outsourcingIds) ? List.of()
                : outsourcingEntryService.list(new LambdaQueryWrapper<PmOutsourcingEntry>()
                        .in(PmOutsourcingEntry::getSourceBillId, outsourcingIds)).stream()
                        .map(PmOutsourcingEntry::getEntryId).toList();
        logIfNoDownstreamEntries(supplyPlan, context, invoice.getSourceOrderId(), purchaseEntryIds,
                productionEntryIds, outsourcingEntryIds);
        List<SagaInstance> activeReverses = new ArrayList<>();
        activeReverses.addAll(listActiveEntryReverseSagas(
                BizSourceBillTypeEnum.ENTRY_SHEET, purchaseEntryIds, context));
        activeReverses.addAll(listActiveEntryReverseSagas(
                BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET, productionEntryIds, context));
        activeReverses.addAll(listActiveEntryReverseSagas(
                BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET, outsourcingEntryIds, context));
        expediteAfterCommit(activeReverses, context);
        if (confirmEntryReversalsSettled(activeReverses.stream().map(SagaInstance::getId).toList())) {
            settleSupplyPlanCommitment(supplyPlan, context);
        }
    }

    /**
     * 记录反查无下游入库单的可观测日志。
     *
     * <p>锚点未命中供货计划且三类入库单皆空时大概率反查断链（正常业务至少采购/生产直接
     * 挂销售订单可命中），warn 留痕；锚点命中而入库单皆空属纯库存出运的正常形态。</p>
     *
     * @param supplyPlan 反查到的供货计划（含已作废口径），未命中为 null
     * @param context 作废冲销上下文
     * @param sourceOrderId 出运计划源销售订单 ID
     * @param purchaseEntryIds 采购入库单 ID 集合
     * @param productionEntryIds 生产入库单 ID 集合
     * @param outsourcingEntryIds 委外入库单 ID 集合
     */
    private void logIfNoDownstreamEntries(BizSupplyPlanBase supplyPlan, InvoiceRevokeSagaContext context,
                                          Long sourceOrderId, List<Long> purchaseEntryIds,
                                          List<Long> productionEntryIds, List<Long> outsourcingEntryIds) {
        if (!purchaseEntryIds.isEmpty() || !productionEntryIds.isEmpty() || !outsourcingEntryIds.isEmpty()) {
            return;
        }
        if (supplyPlan == null) {
            log.warn("出运计划作废冲销收尾锚点未命中供货计划且未反查到任何下游入库单，拨快与承诺收口均无着落，invoiceId={}，sourceOrderId={}",
                    context.getRootInvoiceId(), sourceOrderId);
        } else {
            log.info("出运计划作废冲销收尾未反查到下游入库单（纯库存出运），仅收口供货计划承诺，invoiceId={}",
                    context.getRootInvoiceId());
        }
    }

    /**
     * 确认拨快过的入库冲销 Saga 是否全部到达终态。
     *
     * <p>承诺清零（动作 38）与入库冲销内的补占释放操作同一批预留行，补占释放要求预留
     * 仍有未分配量：清零先到会把预留清空，使后续入库冲销重试在释放步骤被 51017 确定性
     * 拒绝。只有全部拨快对象已终态（已完成或已放弃，不会再释放）时才允许收口承诺；
     * 仍有未终态实例时顺延，交由恢复任务或人工闭环。</p>
     *
     * @param sagaIds 本次拨快过的入库冲销 Saga ID 集合
     * @return true 表示全部终态或本次未拨快任何 Saga，可以收口承诺
     */
    private boolean confirmEntryReversalsSettled(List<Long> sagaIds) {
        if (CollUtil.isEmpty(sagaIds)) {
            return true;
        }
        for (SagaInstance instance : sagaService.listByIds(sagaIds)) {
            if (!SagaInstanceStatusEnum.isTerminal(instance.getSagaStatus())) {
                log.info("入库冲销 Saga 未到终态，供货计划承诺收口顺延至恢复任务或人工闭环，sagaId={}，sagaStatus={}",
                        instance.getId(), instance.getSagaStatus());
                return false;
            }
        }
        return true;
    }

    /**
     * 收口供货计划承诺：优先按原冻结报文强制重试仍活动的清零 Saga（终态事实下幂等），
     * 无活动实例（含已按中间态成功落空的错跑场景）时补登记一次清零 Saga。
     *
     * <p>补登记经 registerClose 内部按实时承诺汇总组装报文，残留已清零时自然跳过登记，
     * 幂等安全。</p>
     *
     * @param supplyPlan 反查到的供货计划（含已作废口径），未命中为 null 时跳过
     * @param context 作废冲销上下文
     */
    private void settleSupplyPlanCommitment(BizSupplyPlanBase supplyPlan, InvoiceRevokeSagaContext context) {
        if (supplyPlan == null) {
            return;
        }
        List<SagaInstance> actives = sagaService.list(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, BizSourceBillTypeEnum.SUPPLY_PLAN.getValue())
                .eq(SagaInstance::getBusinessId, supplyPlan.getId())
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.REVOKE.getEventType())
                .eq(SagaInstance::getOrgId, context.getOrgId())
                .isNotNull(SagaInstance::getActiveBusinessKey));
        if (!actives.isEmpty()) {
            SagaTransactionSupport.afterCommit(() -> {
                for (SagaInstance active : actives) {
                    sagaRecoveryService.retryNow(active.getId(), true);
                    log.info("出运计划作废冲销收尾已重试供货计划承诺清零 Saga，invoiceId={}，planId={}，sagaId={}",
                            context.getRootInvoiceId(), supplyPlan.getId(), active.getId());
                }
            });
            return;
        }
        supplyPlanReservationSagaService.registerClose(supplyPlan,
                supplyPlanProductService.listBySupplyPlanId(supplyPlan.getId()));
        log.info("出运计划作废冲销收尾已补登记供货计划承诺清零 Saga，invoiceId={}，planId={}",
                context.getRootInvoiceId(), supplyPlan.getId());
    }

    /**
     * 列出指定入库单类型下仍在活动的入库冲销 Saga。
     *
     * <p>活动口径与登记侧一致：businessType=入库单类型、businessId=入库单 ID、REVOKE
     * 事件且存在活动业务键。</p>
     *
     * @param entryBillType 入库单类型
     * @param entryIds 入库单 ID 集合
     * @param context 作废冲销上下文
     * @return 活动的入库冲销 Saga 集合
     */
    private List<SagaInstance> listActiveEntryReverseSagas(BizSourceBillTypeEnum entryBillType, List<Long> entryIds,
                                                           InvoiceRevokeSagaContext context) {
        if (CollUtil.isEmpty(entryIds)) {
            return List.of();
        }
        return sagaService.list(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, entryBillType.getValue())
                .in(SagaInstance::getBusinessId, entryIds)
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.REVOKE.getEventType())
                .eq(SagaInstance::getOrgId, context.getOrgId())
                .isNotNull(SagaInstance::getActiveBusinessKey));
    }

    /**
     * 登记本收尾事务提交后串行拨快下游入库冲销 Saga。
     *
     * <p>本收尾运行在本地步骤事务（REQUIRES_NEW）内，同步拨快会把下游 Saga 的租约领取
     * 与状态 CAS 并入本事务，行锁持有到本事务结束：下游收尾自己的本地步骤事务提交将
     * 撞上这把锁等待锁超时，动作 13 在途关闭登记随其事务一起回滚；本事务最终也会因
     * 长持锁后的版本冲突回滚，连远程步骤的成功推进一并丢失（TX-157⑧）。登记到提交后
     * 投递独立线程串行执行，最后完成的冲销收尾能看见兄弟终态并兜底承诺清零；本收尾
     * 事务回滚时拨快一并取消，由退避重试兜底。</p>
     *
     * @param actives 仍在活动的入库冲销 Saga 集合
     * @param context 作废冲销上下文
     */
    private void expediteAfterCommit(List<SagaInstance> actives, InvoiceRevokeSagaContext context) {
        if (actives.isEmpty()) {
            return;
        }
        SagaTransactionSupport.afterCommit(() -> {
            for (SagaInstance active : actives) {
                sagaRecoveryService.retryNow(active.getId(), true);
                log.info("出运计划作废冲销完成，已拨快下游入库冲销 Saga，invoiceId={}，entryBillType={}，entryId={}，sagaId={}",
                        context.getRootInvoiceId(), active.getBusinessType(), active.getBusinessId(), active.getId());
            }
        });
    }
}
