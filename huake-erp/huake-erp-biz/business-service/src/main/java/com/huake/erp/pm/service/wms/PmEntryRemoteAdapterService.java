package com.huake.erp.pm.service.wms;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.BizProductionOrderProductService;
import com.huake.erp.business.service.wms.common.InTransitRelatedOrderResolver;
import com.huake.erp.business.service.wms.common.OrderTransitCloseSagaService;
import com.huake.erp.business.service.wms.common.SaleOriginSourceSupport;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.pm.dao.PmOutsourcingEntryMapper;
import com.huake.erp.pm.dao.PmProductionEntryMapper;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingEntryPositionSel;
import com.huake.erp.pm.entity.PmOutsourcingEntryProduct;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingOrderProduct;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.entity.PmProductionEntryPositionSel;
import com.huake.erp.pm.entity.PmProductionEntryProduct;
import com.huake.erp.pm.service.PmOutsourcingEntryProductService;
import com.huake.erp.pm.service.PmOutsourcingOrderProductService;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
import com.huake.erp.pm.service.PmProductionEntryProductService;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.TransitBillInfoDto;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryPositionSel;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import com.huake.erp.wms.internal.model.EntryConfirmResult;
import com.huake.erp.wms.service.EntryInboundSagaService;
import com.huake.erp.wms.service.EntryReverseFinishSagaHandler;
import com.huake.erp.wms.service.EntrySagaContext;
import com.huake.erp.wms.service.OutsourcingEntryCompletionSagaHandler;
import com.huake.erp.wms.service.ProductionEntryCompletionSagaHandler;
import com.huake.erp.wms.service.inv.WmsActualReceiptPositionPersistenceService;
import com.huake.erp.wms.service.inv.WmsInboundCostIntegrationService;
import com.huake.erp.wms.service.wms.WmsEntryRemoteService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 生产、委外入库适配层。只负责把两套业务实体转换为公共入库远程命令。
 */
@Service
public class PmEntryRemoteAdapterService {

    @Resource
    private WmsEntryRemoteService entryRemoteService;
    @Resource
    private WmsInboundCostIntegrationService inboundCostIntegrationService;
    @Resource
    private WmsActualReceiptPositionPersistenceService wmsActualReceiptPositionPersistenceService;
    @Resource
    private PmProductionEntryProductService productionProductService;
    @Resource
    private PmOutsourcingEntryProductService outsourcingProductService;
    @Resource
    private BizProductionOrderBaseMapper productionOrderBaseMapper;
    @Resource
    private BizProductionOrderProductService productionOrderProductService;
    @Resource
    private PmOutsourcingOrderProductService outsourcingOrderProductService;
    @Resource
    private PmOutsourcingOrderService outsourcingOrderService;
    @Resource
    private PmProductionEntryMapper productionEntryMapper;
    @Resource
    private PmOutsourcingEntryMapper outsourcingEntryMapper;
    @Resource
    private EntryInboundSagaService entryInboundSagaService;
    @Resource
    private InTransitRelatedOrderResolver inTransitRelatedOrderResolver;
    @Resource
    private OrderTransitCloseSagaService orderTransitCloseSagaService;

    /**
     * 在生产入库审核事务内登记确认 Saga：确认入库（动作 3/36）-> ERP 完成处理器。
     *
     * @param entry 生产入库单
     * @param products 入库产品行
     * @param sourceOrder 来源生产任务单
     */
    public void registerConfirmProduction(PmProductionEntry entry, List<PmProductionEntryProduct> products,
                                          BizProductionOrderBase sourceOrder) {
        // 入库日期为日期粒度时补齐时分秒并回写，库存生效时间不再落在零点
        stampProductionEffectiveTime(entry);
        WmsEntryRemoteService.EntryInboundCommand command = productionInboundCommand(entry, products, sourceOrder);
        entryInboundSagaService.registerConfirm(command, ProductionEntryCompletionSagaHandler.HANDLER_KEY,
                JSON.toJSONString(entrySagaContext(entry.getEntryId(), entry.getBillCode(), entry.getTenantId(),
                        entry.getOrgId(), BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(),
                        entry.getSourceBillType())));
    }

    /**
     * 在委外入库审核事务内登记确认 Saga：确认入库（动作 3/36）-> ERP 完成处理器。
     *
     * @param entry 委外入库单
     * @param products 入库产品行
     * @param sourceOrder 来源委外订单
     */
    public void registerConfirmOutsourcing(PmOutsourcingEntry entry, List<PmOutsourcingEntryProduct> products,
                                           PmOutsourcingOrder sourceOrder) {
        // 入库日期为日期粒度时补齐时分秒并回写，库存生效时间不再落在零点
        stampOutsourcingEffectiveTime(entry);
        WmsEntryRemoteService.EntryInboundCommand command = outsourcingInboundCommand(entry, products, sourceOrder);
        entryInboundSagaService.registerConfirm(command, OutsourcingEntryCompletionSagaHandler.HANDLER_KEY,
                JSON.toJSONString(entrySagaContext(entry.getEntryId(), entry.getBillCode(), entry.getTenantId(),
                        entry.getOrgId(), BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue(),
                        entry.getSourceBillType())));
    }

    /**
     * 确认入库成功后的生产入库 ERP 完成链路：成本结转、实收仓位持久化、系统批次回写。
     *
     * @param entry 生产入库单
     * @param products 入库产品行
     * @param sourceOrder 来源生产任务单
     * @param action 冻结的确认动作类型
     * @param resultData 固化回执还原对象
     * @return 入库确认结果
     */
    public EntryConfirmResult completeProductionInbound(PmProductionEntry entry,
                                                        List<PmProductionEntryProduct> products,
                                                        BizProductionOrderBase sourceOrder,
                                                        WmsActionTypeEnum action, Object resultData) {
        WmsEntryRemoteService.EntryInboundCommand command = productionInboundCommand(entry, products, sourceOrder);
        EntryConfirmResult confirmResult = entryRemoteService.toConfirmResult(command, action, resultData);
        inboundCostIntegrationService.settle(command, confirmResult);
        Map<Long, String> batches = confirmResult.getSystemBatchNos();
        wmsActualReceiptPositionPersistenceService.persistProduction(entry, products);
        productionProductService.updateBatchById(toProductionUpdates(products, batches));
        return confirmResult;
    }

    /**
     * 确认入库成功后的委外入库 ERP 完成链路：成本结转、实收仓位持久化、系统批次回写。
     *
     * @param entry 委外入库单
     * @param products 入库产品行
     * @param sourceOrder 来源委外订单
     * @param action 冻结的确认动作类型
     * @param resultData 固化回执还原对象
     * @return 入库确认结果
     */
    public EntryConfirmResult completeOutsourcingInbound(PmOutsourcingEntry entry,
                                                         List<PmOutsourcingEntryProduct> products,
                                                         PmOutsourcingOrder sourceOrder,
                                                         WmsActionTypeEnum action, Object resultData) {
        WmsEntryRemoteService.EntryInboundCommand command = outsourcingInboundCommand(entry, products, sourceOrder);
        EntryConfirmResult confirmResult = entryRemoteService.toConfirmResult(command, action, resultData);
        inboundCostIntegrationService.settle(command, confirmResult);
        Map<Long, String> batches = confirmResult.getSystemBatchNos();
        wmsActualReceiptPositionPersistenceService.persistOutsourcing(entry, products);
        outsourcingProductService.updateBatchById(toOutsourcingUpdates(products, batches));
        return confirmResult;
    }

    /**
     * 在生产入库作废事务内登记冲销 Saga：保护准备（动作 18）-> 冲销入库（动作 4）
     * -> 门禁提交（动作 19）-> ERP 冲销收尾。
     *
     * @param entry 生产入库单
     * @param products 入库产品行
     * @param waitForSagaIds 需先完成的出运撤销 Saga ID 集合；为空表示无前置
     * @return 本次登记（或已存在）的冲销 Saga ID
     */
    public Long registerReverseProduction(PmProductionEntry entry, List<PmProductionEntryProduct> products,
                                          Collection<Long> waitForSagaIds) {
        BizProductionOrderBase sourceOrder = productionOrderBaseMapper.selectById(entry.getSourceBillId());
        if (sourceOrder == null) {
            throw new IllegalArgumentException("生产订单不存在");
        }
        WmsEntryBase base = toBase(entry);
        List<WmsEntryProduct> wmsProducts = toWmsProducts(products);
        return entryInboundSagaService.registerReverse(
                new WmsEntryRemoteService.EntryReverseCommand(base, wmsProducts,
                        BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(),
                        productionSourceContext(sourceOrder, products)),
                new WmsEntryRemoteService.EntryGuardCommand(base, wmsProducts,
                        BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue()),
                entrySagaContext(entry.getEntryId(), entry.getBillCode(), entry.getTenantId(),
                        entry.getOrgId(), BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(),
                        entry.getSourceBillType()), EntryReverseFinishSagaHandler.HANDLER_KEY, waitForSagaIds);
    }

    /**
     * 在委外入库作废事务内登记冲销 Saga：保护准备（动作 18）-> 冲销入库（动作 4）
     * -> 门禁提交（动作 19）-> ERP 冲销收尾。
     *
     * @param entry 委外入库单
     * @param products 入库产品行
     * @param waitForSagaIds 需先完成的出运撤销 Saga ID 集合；为空表示无前置
     * @return 本次登记（或已存在）的冲销 Saga ID
     */
    public Long registerReverseOutsourcing(PmOutsourcingEntry entry, List<PmOutsourcingEntryProduct> products,
                                           Collection<Long> waitForSagaIds) {
        PmOutsourcingOrder sourceOrder = outsourcingOrderService.getById(entry.getSourceBillId());
        if (sourceOrder == null) {
            throw new IllegalArgumentException("委外订单不存在");
        }
        WmsEntryBase base = toBase(entry);
        List<WmsEntryProduct> wmsProducts = toWmsProducts(products);
        return entryInboundSagaService.registerReverse(
                new WmsEntryRemoteService.EntryReverseCommand(base, wmsProducts,
                        BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue(),
                        outsourcingSourceContext(sourceOrder, products)),
                new WmsEntryRemoteService.EntryGuardCommand(base, wmsProducts,
                        BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue()),
                entrySagaContext(entry.getEntryId(), entry.getBillCode(), entry.getTenantId(),
                        entry.getOrgId(), BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue(),
                        entry.getSourceBillType()), EntryReverseFinishSagaHandler.HANDLER_KEY, waitForSagaIds);
    }

    /**
     * 生产入库冲销收尾：清除门禁操作号、源生产任务单已作废/已关闭时补关冲销退回的在途，
     * 再按 WMS 冲销操作号结转生产入库冲销成本。
     *
     * @param entryId 生产入库单 ID
     * @param operationId WMS 冲销操作号
     */
    public void finishProductionReverse(Long entryId, String operationId) {
        PmProductionEntry entry = productionEntryMapper.selectById(entryId);
        if (entry == null) {
            return;
        }
        productionEntryMapper.update(null, new LambdaUpdateWrapper<PmProductionEntry>()
                .set(PmProductionEntry::getWmsGuardPrepareOperationId, null)
                .eq(PmProductionEntry::getEntryId, entryId)
                .isNotNull(PmProductionEntry::getWmsGuardPrepareOperationId));
        // 先补关冲销退回的在途再结转成本：源任务单作废/关闭事务内按当时在途实况登记关闭，
        // 已全部入库时剩余量为 0 会跳过登记，冲销动作 4 退回的在途不补关将永久虚挂
        closeVoidedProductionTransit(entry);
        inboundCostIntegrationService.settleProductionReverse(toBase(entry),
                toWmsProducts(productionProductService.getPdList(entryId)), operationId);
    }

    /**
     * 源生产任务单已作废/已关闭时，补登记冲销退回在途的关闭 Saga（动作 13）。
     *
     * <p>与作废/关闭事务内的 closeProductionTransit 同键登记；普通撤回入库单（源任务单
     * 仍在执行）不关闭在途，退回的货仍应在途等待重新入库。</p>
     *
     * @param entry 生产入库单
     */
    private void closeVoidedProductionTransit(PmProductionEntry entry) {
        BizProductionOrderBase order = productionOrderBaseMapper.selectById(entry.getSourceBillId());
        if (order == null || (!BizOrderStatusEnum.CANCELLED.getValue().equals(order.getOrderStatus())
                && !BizOrderStatusEnum.CLOSED.getValue().equals(order.getOrderStatus()))) {
            return;
        }
        TransitBillInfoDto bill = new TransitBillInfoDto();
        bill.setTransitBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        bill.setTransitBillId(order.getId());
        bill.setTransitBillCode(order.getOrderCode());
        bill.setTransitBillCreatorId(order.getPreparedBy());
        orderTransitCloseSagaService.registerTransitCloseAfterReverse(List.of(bill), order.getOrgId(),
                BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(), order.getId(),
                "ERP-PROD-TRANSIT-CLOSE-");
    }

    /**
     * 委外入库冲销收尾：清除门禁操作号、源委外订单已作废/已关闭时补关冲销退回的在途，
     * 再按 WMS 冲销操作号结转委外入库冲销成本。
     *
     * @param entryId 委外入库单 ID
     * @param operationId WMS 冲销操作号
     */
    public void finishOutsourcingReverse(Long entryId, String operationId) {
        PmOutsourcingEntry entry = outsourcingEntryMapper.selectById(entryId);
        if (entry == null) {
            return;
        }
        outsourcingEntryMapper.update(null, new LambdaUpdateWrapper<PmOutsourcingEntry>()
                .set(PmOutsourcingEntry::getWmsGuardPrepareOperationId, null)
                .eq(PmOutsourcingEntry::getEntryId, entryId)
                .isNotNull(PmOutsourcingEntry::getWmsGuardPrepareOperationId));
        // 先补关冲销退回的在途再结转成本，理由同生产入库冲销收尾
        closeVoidedOutsourcingTransit(entry);
        inboundCostIntegrationService.settleOutsourcingReverse(toBase(entry),
                toWmsProducts(outsourcingProductService.getPdList(entryId)), operationId);
    }

    /**
     * 源委外订单已作废/已关闭时，补登记冲销退回在途的关闭 Saga（动作 13）。
     *
     * <p>与作废/关闭事务内的 closeOutsourcingTransit 同键登记；普通撤回入库单（源委外
     * 订单仍在执行）不关闭在途，退回的货仍应在途等待重新入库。</p>
     *
     * @param entry 委外入库单
     */
    private void closeVoidedOutsourcingTransit(PmOutsourcingEntry entry) {
        PmOutsourcingOrder order = outsourcingOrderService.getById(entry.getSourceBillId());
        if (order == null || (!BizOrderStatusEnum.CANCELLED.getValue().equals(order.getBillStatus())
                && !BizOrderStatusEnum.CLOSED.getValue().equals(order.getBillStatus()))) {
            return;
        }
        TransitBillInfoDto bill = new TransitBillInfoDto();
        bill.setTransitBillType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        bill.setTransitBillId(order.getOrderId());
        bill.setTransitBillCode(order.getBillCode());
        bill.setTransitBillCreatorId(order.getPreparedBy());
        orderTransitCloseSagaService.registerTransitCloseAfterReverse(List.of(bill), order.getOrgId(),
                BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), order.getOrderId(),
                "ERP-OB-TRANSIT-CLOSE-");
    }

    /**
     * 组装生产入库确认命令，登记与完成链路共用，保证报文一致。
     */
    public WmsEntryRemoteService.EntryInboundCommand productionInboundCommand(
            PmProductionEntry entry, List<PmProductionEntryProduct> products, BizProductionOrderBase sourceOrder) {
        return new WmsEntryRemoteService.EntryInboundCommand(
                toBase(entry), toWmsProducts(products), BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(),
                reservationContext(sourceOrder), productionSourceContext(sourceOrder, products))
                .withTransitRemaining(productionTransitRemaining(entry, sourceOrder, products));
    }

    /**
     * 组装委外入库确认命令，登记与完成链路共用，保证报文一致。
     */
    public WmsEntryRemoteService.EntryInboundCommand outsourcingInboundCommand(
            PmOutsourcingEntry entry, List<PmOutsourcingEntryProduct> products, PmOutsourcingOrder sourceOrder) {
        return new WmsEntryRemoteService.EntryInboundCommand(
                toBase(entry), toWmsProducts(products), BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue(),
                reservationContext(sourceOrder), outsourcingSourceContext(sourceOrder, products))
                .withTransitRemaining(outsourcingTransitRemaining(entry, sourceOrder, products));
    }

    /**
     * 生产入库各执行行的来源在途余量：生产任务行计划量 − 同任务已确认/执行中入库量（不含本单）。
     *
     * <p>余量与任务审批形成的在途量同口径（行计划量）；赠品/次品入库不冲销在途，
     * 本单与其余同任务单据的赠品/次品量均不参与消耗统计。</p>
     */
    private Map<Long, BigDecimal> productionTransitRemaining(PmProductionEntry entry,
                                                             BizProductionOrderBase sourceOrder,
                                                             List<PmProductionEntryProduct> products) {
        if (isNonOffsetEntryType(entry.getEntryType())) {
            return null;
        }
        Map<String, BigDecimal> plannedBySku = new HashMap<>();
        for (BizProductionOrderProduct source : productionOrderProductService
                .getBizProductionOrderProductByOrderId(sourceOrder.getId())) {
            plannedBySku.merge(skuKey(source.getPdId(), source.getSkuPdId()),
                    nullToZero(source.getProductionNum()), BigDecimal::add);
        }
        Map<String, BigDecimal> consumedBySku = new HashMap<>();
        List<PmProductionEntry> siblings = productionEntryMapper.selectList(new LambdaQueryWrapper<PmProductionEntry>()
                .eq(PmProductionEntry::getSourceBillId, sourceOrder.getId())
                .in(PmProductionEntry::getBillStatus, WmsEntryRemoteService.TRANSIT_CONSUMING_STATUSES)
                .ne(PmProductionEntry::getEntryId, entry.getEntryId()));
        for (PmProductionEntry sibling : siblings) {
            if (isNonOffsetEntryType(sibling.getEntryType())) {
                continue;
            }
            for (PmProductionEntryProduct row : productionProductService.getPdList(sibling.getEntryId())) {
                consumedBySku.merge(skuKey(row.getPdId(), row.getSkuPdId()), nullToZero(row.getEntryCount()),
                        BigDecimal::add);
            }
        }
        return remainingByExecutionLine(products, PmProductionEntryProduct::getPdId,
                PmProductionEntryProduct::getSkuPdId, PmProductionEntryProduct::getId, plannedBySku, consumedBySku);
    }

    /**
     * 委外入库各执行行的来源在途余量：委外订单行数量 − 同订单已确认/执行中入库量（不含本单）。
     */
    private Map<Long, BigDecimal> outsourcingTransitRemaining(PmOutsourcingEntry entry,
                                                              PmOutsourcingOrder sourceOrder,
                                                              List<PmOutsourcingEntryProduct> products) {
        if (isNonOffsetEntryType(entry.getEntryType())) {
            return null;
        }
        Map<String, BigDecimal> plannedBySku = new HashMap<>();
        for (PmOutsourcingOrderProduct source : outsourcingOrderProductService
                .getProductByOrderId(sourceOrder.getOrderId())) {
            plannedBySku.merge(skuKey(source.getPdId(), source.getSkuPdId()),
                    nullToZero(source.getProductionNum()), BigDecimal::add);
        }
        Map<String, BigDecimal> consumedBySku = new HashMap<>();
        List<PmOutsourcingEntry> siblings = outsourcingEntryMapper.selectList(new LambdaQueryWrapper<PmOutsourcingEntry>()
                .eq(PmOutsourcingEntry::getSourceBillId, sourceOrder.getOrderId())
                .in(PmOutsourcingEntry::getBillStatus, WmsEntryRemoteService.TRANSIT_CONSUMING_STATUSES)
                .ne(PmOutsourcingEntry::getEntryId, entry.getEntryId()));
        for (PmOutsourcingEntry sibling : siblings) {
            if (isNonOffsetEntryType(sibling.getEntryType())) {
                continue;
            }
            for (PmOutsourcingEntryProduct row : outsourcingProductService.getPdList(sibling.getEntryId())) {
                consumedBySku.merge(skuKey(row.getPdId(), row.getSkuPdId()), nullToZero(row.getEntryCount()),
                        BigDecimal::add);
            }
        }
        return remainingByExecutionLine(products, PmOutsourcingEntryProduct::getPdId,
                PmOutsourcingEntryProduct::getSkuPdId, PmOutsourcingEntryProduct::getId, plannedBySku, consumedBySku);
    }

    /**
     * 按执行行汇总来源余量：余量 = 计划量 − 已消耗，下限 0。
     */
    private <T> Map<Long, BigDecimal> remainingByExecutionLine(List<T> products,
                                                               java.util.function.Function<T, Long> pdIdGetter,
                                                               java.util.function.Function<T, Long> skuPdIdGetter,
                                                               java.util.function.Function<T, Long> idGetter,
                                                               Map<String, BigDecimal> plannedBySku,
                                                               Map<String, BigDecimal> consumedBySku) {
        Map<Long, BigDecimal> remaining = new HashMap<>();
        for (T product : products) {
            String skuKey = skuKey(pdIdGetter.apply(product), skuPdIdGetter.apply(product));
            BigDecimal planned = plannedBySku.getOrDefault(skuKey, BigDecimal.ZERO);
            BigDecimal consumed = consumedBySku.getOrDefault(skuKey, BigDecimal.ZERO);
            remaining.put(idGetter.apply(product), planned.subtract(consumed).max(BigDecimal.ZERO));
        }
        return remaining;
    }

    /**
     * 赠品/次品入库不冲销在途，不参与余量口径。
     */
    private boolean isNonOffsetEntryType(Integer entryType) {
        return Objects.equals(entryType, WmsEntryTypeEnum.GIFT.getEntryType())
                || Objects.equals(entryType, WmsEntryTypeEnum.INFERIOR.getEntryType());
    }

    private String skuKey(Long pdId, Long skuPdId) {
        return pdId + "|" + skuPdId;
    }

    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /**
     * 组装入库单 Saga 冻结上下文。
     */
    private EntrySagaContext entrySagaContext(Long entryId, String billCode, Long tenantId, Long orgId,
                                              Integer entryBillType, Integer sourceBillType) {
        EntrySagaContext context = new EntrySagaContext();
        context.setEntryId(entryId);
        context.setBillCode(billCode);
        context.setTenantId(tenantId);
        context.setOrgId(orgId);
        context.setEntryBillType(entryBillType);
        context.setSourceBillType(sourceBillType);
        return context;
    }

    public void cancelProductionGuard(PmProductionEntry entry, List<PmProductionEntryProduct> products) {
        entryRemoteService.cancelGuard(new WmsEntryRemoteService.EntryGuardCommand(
                toBase(entry), toWmsProducts(products), BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue()));
        entry.setWmsGuardPrepareOperationId(null);
    }

    public void cancelOutsourcingGuard(PmOutsourcingEntry entry, List<PmOutsourcingEntryProduct> products) {
        entryRemoteService.cancelGuard(new WmsEntryRemoteService.EntryGuardCommand(
                toBase(entry), toWmsProducts(products), BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue()));
        entry.setWmsGuardPrepareOperationId(null);
    }

    /**
     * 生产入库单入库日期补齐时分秒并回写：零点入库日期按“业务日期当天 + 当前时分秒”
     * 回写单据，本次与后续重复组装报文读取同一落库值，库存生效时间不落在零点。
     *
     * @param entry 生产入库单
     */
    private void stampProductionEffectiveTime(PmProductionEntry entry) {
        Date stamped = WmsEntryRemoteService.ensureTimeOfDay(entry.getEntryDate());
        if (stamped == entry.getEntryDate()) {
            return;
        }
        entry.setEntryDate(stamped);
        productionEntryMapper.update(null, new LambdaUpdateWrapper<PmProductionEntry>()
                .eq(PmProductionEntry::getEntryId, entry.getEntryId())
                .set(PmProductionEntry::getEntryDate, stamped));
    }

    /**
     * 委外入库单入库日期补齐时分秒并回写，口径同生产入库单。
     *
     * @param entry 委外入库单
     */
    private void stampOutsourcingEffectiveTime(PmOutsourcingEntry entry) {
        Date stamped = WmsEntryRemoteService.ensureTimeOfDay(entry.getEntryDate());
        if (stamped == entry.getEntryDate()) {
            return;
        }
        entry.setEntryDate(stamped);
        outsourcingEntryMapper.update(null, new LambdaUpdateWrapper<PmOutsourcingEntry>()
                .eq(PmOutsourcingEntry::getEntryId, entry.getEntryId())
                .set(PmOutsourcingEntry::getEntryDate, stamped));
    }

    private WmsEntryBase toBase(Object source) {
        WmsEntryBase target = new WmsEntryBase();
        BeanUtil.copyProperties(source, target);
        if (source instanceof PmProductionEntry entry) {
            target.setEntryId(entry.getEntryId());
            target.setBillCode(entry.getBillCode());
            target.setEntryDate(entry.getEntryDate());
            target.setPreparedBy(entry.getPreparedBy());
            target.setOrgId(entry.getOrgId());
            target.setWarehouseId(entry.getWarehouseId());
            target.setSourceBillId(entry.getSourceBillId());
        }
        if (source instanceof PmOutsourcingEntry entry) {
            target.setEntryId(entry.getEntryId());
            target.setBillCode(entry.getBillCode());
            target.setEntryDate(entry.getEntryDate());
            target.setPreparedBy(entry.getPreparedBy());
            target.setOrgId(entry.getOrgId());
            target.setWarehouseId(entry.getWarehouseId());
            target.setSourceBillId(entry.getSourceBillId());
        }
        return target;
    }

    private List<WmsEntryProduct> toWmsProducts(List<?> products) {
        return products.stream().map(source -> {
            WmsEntryProduct target = new WmsEntryProduct();
            BeanUtil.copyProperties(source, target);
            if (source instanceof PmProductionEntryProduct product) {
                target.setWarehouseEntryCount(product.getEntryCount());
                target.setFreightSpaceList(Objects.requireNonNullElse(product.getPositionSelList(), List.of())
                        .stream().map(this::toPosition).toList());
            }
            if (source instanceof PmOutsourcingEntryProduct product) {
                target.setWarehouseEntryCount(product.getEntryCount());
                target.setFreightSpaceList(Objects.requireNonNullElse(product.getPositionSelList(), List.of())
                        .stream().map(this::toPosition).toList());
            }
            return target;
        }).toList();
    }

    private WmsEntryPositionSel toPosition(Object source) {
        WmsEntryPositionSel target = new WmsEntryPositionSel();
        BeanUtil.copyProperties(source, target);
        if (source instanceof PmProductionEntryPositionSel position) {
            target.setOrderRelatedId(position.getPdRelatedId());
        }
        if (source instanceof PmOutsourcingEntryPositionSel position) {
            target.setOrderRelatedId(position.getPdRelatedId());
        }
        return target;
    }

    private List<PmProductionEntryProduct> toProductionUpdates(List<PmProductionEntryProduct> products,
                                                               Map<Long, String> batches) {
        return products.stream().filter(product -> batches.containsKey(product.getId())).map(product -> {
            PmProductionEntryProduct update = new PmProductionEntryProduct();
            update.setId(product.getId());
            update.setSystemBatchNo(batches.get(product.getId()));
            return update;
        }).toList();
    }

    private List<PmOutsourcingEntryProduct> toOutsourcingUpdates(List<PmOutsourcingEntryProduct> products,
                                                                 Map<Long, String> batches) {
        return products.stream().filter(product -> batches.containsKey(product.getId())).map(product -> {
            PmOutsourcingEntryProduct update = new PmOutsourcingEntryProduct();
            update.setId(product.getId());
            update.setSystemBatchNo(batches.get(product.getId()));
            return update;
        }).toList();
    }

    private WmsEntryRemoteService.EntryReservationContext reservationContext(BizProductionOrderBase order) {
        Long supplyPlanId = order.getSourceOrderId();
        return new WmsEntryRemoteService.EntryReservationContext(order.getFreezeRelOrderType(),
                order.getFreezeRelOrderId(), order.getFreezeRelOrderCode(), order.getFreezeRelCreateBy(),
                supplyPlanId, BizSourceBillTypeEnum.SUPPLY_PLAN.getValue(), BizPdStockUpEnum.PRODUCTION.getStockUp());
    }

    private WmsEntryRemoteService.EntryReservationContext reservationContext(PmOutsourcingOrder order) {
        Long supplyPlanId = null;
        if (Objects.equals(order.getSourceOrderType(), BizSourceBillTypeEnum.SUPPLY_PLAN.getValue())) {
            supplyPlanId = order.getSourceOrderId();
        } else if (Objects.equals(order.getSourceOrderType(), BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue())) {
            BizProductionOrderBase productionOrder = productionOrderBaseMapper.selectById(order.getSourceOrderId());
            supplyPlanId = productionOrder == null ? null : productionOrder.getSourceOrderId();
        }
        return new WmsEntryRemoteService.EntryReservationContext(order.getFreezeRelOrderType(),
                order.getFreezeRelOrderId(), order.getFreezeRelOrderCode(), order.getFreezeRelCreateBy(),
                supplyPlanId, BizSourceBillTypeEnum.SUPPLY_PLAN.getValue(), BizPdStockUpEnum.OUTSOURCING.getStockUp());
    }

    /**
     * 生产入库不冗余保存来源行，确认和冲销时以来源订单、产品、SKU 严格定位。
     */
    private WmsEntryRemoteService.EntrySourceContext productionSourceContext(
            BizProductionOrderBase sourceOrder, List<PmProductionEntryProduct> entryProducts) {
        List<BizProductionOrderProduct> sourceProducts = productionOrderProductService
                .getBizProductionOrderProductByOrderId(sourceOrder.getId());
        Map<Long, Long> sourceLineByExecutionLine = new HashMap<>();
        for (PmProductionEntryProduct entryProduct : entryProducts) {
            List<BizProductionOrderProduct> matches = sourceProducts.stream()
                    .filter(source -> Objects.equals(source.getPdId(), entryProduct.getPdId())
                            && Objects.equals(source.getSkuPdId(), entryProduct.getSkuPdId()))
                    .toList();
            if (matches.size() != 1) {
                throw new IllegalArgumentException("生产订单产品行不存在或不唯一");
            }
            sourceLineByExecutionLine.put(entryProduct.getId(), matches.get(0).getId());
        }
        return new WmsEntryRemoteService.EntrySourceContext(sourceBill(
                BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(), sourceOrder.getId(),
                sourceOrder.getOrderCode(), sourceOrder.getPreparedBy()), sourceLineByExecutionLine,
                // 销售流转生成的生产订单源头为销售订单，无销售关联时为生产订单自身
                SaleOriginSourceSupport.originOf(sourceOrder));
    }

    /**
     * 委外入库不冗余保存来源行，确认和冲销时以来源订单、产品、SKU 严格定位。
     */
    private WmsEntryRemoteService.EntrySourceContext outsourcingSourceContext(
            PmOutsourcingOrder sourceOrder, List<PmOutsourcingEntryProduct> entryProducts) {
        List<com.huake.erp.pm.entity.PmOutsourcingOrderProduct> sourceProducts = outsourcingOrderProductService
                .getProductByOrderId(sourceOrder.getOrderId());
        if (sourceProducts.isEmpty()) {
            throw new IllegalArgumentException("委外订单不存在或没有产品行");
        }
        Map<Long, Long> sourceLineByExecutionLine = new HashMap<>();
        for (PmOutsourcingEntryProduct entryProduct : entryProducts) {
            List<com.huake.erp.pm.entity.PmOutsourcingOrderProduct> matches = sourceProducts.stream()
                    .filter(source -> Objects.equals(source.getPdId(), entryProduct.getPdId())
                            && Objects.equals(source.getSkuPdId(), entryProduct.getSkuPdId()))
                    .toList();
            if (matches.size() != 1) {
                throw new IllegalArgumentException("委外订单产品行不存在或不唯一");
            }
            sourceLineByExecutionLine.put(entryProduct.getId(), matches.get(0).getProductId());
        }
        return new WmsEntryRemoteService.EntrySourceContext(sourceBill(
                BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), sourceOrder.getOrderId(),
                sourceOrder.getBillCode(), sourceOrder.getPreparedBy()), sourceLineByExecutionLine,
                // 销售/售后经供货计划转单生成的委外订单，入库流水源头与在途形成同口径取关联销售订单；
                // 手工委外无关联快照时为 null，源头回落为委外订单本身
                inTransitRelatedOrderResolver.resolveOriginSourceBill(sourceOrder.getFreezeRelOrderType(),
                        sourceOrder.getFreezeRelOrderId(), sourceOrder.getFreezeRelOrderCode(),
                        sourceOrder.getFreezeRelCreateBy()));
    }

    private BusinessBillInfoDto sourceBill(Integer type, Long id, String code, Long creatorId) {
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(type);
        bill.setBusinessBillId(id);
        bill.setBusinessBillCode(code);
        bill.setBusinessBillCreatorId(creatorId);
        return bill;
    }
}
