package com.huake.erp.business.service.cancel;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizProductionOrderBaseService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.supply.BizSupplyPlanAggregateQueryService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingEntryProduct;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.entity.PmProductionEntryProduct;
import com.huake.erp.pm.entity.PmProductionReturnEntry;
import com.huake.erp.pm.entity.PmProductionReturnEntryProduct;
import com.huake.erp.pm.service.PmOutsourcingEntryProductService;
import com.huake.erp.pm.service.PmOutsourcingEntryService;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
import com.huake.erp.pm.service.PmProductionEntryProductService;
import com.huake.erp.pm.service.PmProductionEntryService;
import com.huake.erp.pm.service.PmProductionReturnEntryProductService;
import com.huake.erp.pm.service.PmProductionReturnEntryService;
import com.huake.erp.pm.service.wms.EntryCancelCheckCommand;
import com.huake.erp.pm.service.wms.EntryCancelInventoryQueryService;
import com.huake.erp.pm.service.wms.EntryCancelInventoryQueryService.EntryInventoryCheckContext;
import com.huake.erp.pm.service.wms.EntryCancelInventoryQueryService.EntryProductCheckItem;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.service.WmsEntryBaseService;
import com.huake.erp.wms.service.WmsEntryProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 按订单实际作废范围，只读检查下游入库批次的有效引用。
 *
 * @author kimi0614
 * @since 2026-10-21
 */
@Slf4j
@Service
public class OrderCancelInventoryCheckService {

    @Resource
    private BizSupplyPlanAggregateQueryService supplyPlanAggregateQueryService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizProductionOrderBaseService productionOrderService;
    @Resource
    private PmOutsourcingOrderService outsourcingOrderService;
    @Resource
    private WmsEntryBaseService entryService;
    @Resource
    private WmsEntryProductService entryProductService;
    @Resource
    private PmProductionEntryService productionEntryService;
    @Resource
    private PmProductionEntryProductService productionEntryProductService;
    @Resource
    private PmOutsourcingEntryService outsourcingEntryService;
    @Resource
    private PmOutsourcingEntryProductService outsourcingEntryProductService;
    @Resource
    private PmProductionReturnEntryService returnEntryService;
    @Resource
    private PmProductionReturnEntryProductService returnEntryProductService;
    @Resource
    private EntryCancelInventoryQueryService inventoryQueryService;

    /**
     * 发起作废及最终审批执行前检查引用；销售只排除本销售单，独立采购不排除任何单据。
     *
     * @param orderId   作废根订单 ID
     * @param orderType 作废根订单类型
     * @throws ServiceException 入库批次缺失、身份异常或被其他单据有效引用
     */
    public void check(Long orderId, Integer orderType) {
        log.info("订单作废入库批次引用校验，orderId={}，orderType={}", orderId, orderType);
        // 1. 独立采购覆盖合并母子单；销售沿实际执行口径选择供货计划或直挂订单。
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(orderType)) {
            BizPurchaseOrderBase purchase = purchaseOrderService.checkAndGetOrder(orderId);
            checkStandardEntries(expandPurchases(List.of(purchase)), new EntryCancelCheckCommand(Set.of(), null, null));
        } else if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(orderType)
                || BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(orderType)) {
            checkSaleEntries(orderId, orderType);
        }
        log.info("订单作废入库批次引用校验通过，orderId={}，orderType={}", orderId, orderType);
    }

    private void checkSaleEntries(Long orderId, Integer orderType) {
        // 拆单后一张销售订单可挂多张非作废供货计划单，作废链路逐张级联，校验范围必须同源同集合。
        List<Long> planIds = supplyPlanAggregateQueryService.listActivePlans(orderId).stream()
                .map(BizSupplyPlanBase::getId).toList();
        List<Long> sourceIds = planIds.isEmpty() ? List.of(orderId) : planIds;
        EntryCancelCheckCommand command = new EntryCancelCheckCommand(Set.copyOf(sourceIds), orderType, orderId);
        Set<Long> standardEntrySourceIds = expandPurchases(purchaseOrderService.getPurchaseOrderBySourceOrderIds(sourceIds));
        Set<Long> productionIds = productionOrderService.getProductionOrderBySourceOrderIds(sourceIds).stream()
                .map(BizProductionOrderBase::getId).collect(Collectors.toSet());
        // 生产作废也处理旧制普通入库，不能只查生产入库单。
        standardEntrySourceIds.addAll(productionIds);
        checkStandardEntries(standardEntrySourceIds, command);
        checkProductionEntries(productionIds, command);
        Set<Long> returnSourceIds = new HashSet<>(productionIds);
        // 无供货计划时实际作废仅处理采购、生产，不扩大到未级联的委外订单。
        if (!planIds.isEmpty()) {
            Set<Long> outsourcingIds = outsourcingOrderService.getOutsourcingOrderBySourceOrderIds(sourceIds).stream()
                    .map(PmOutsourcingOrder::getOrderId).collect(Collectors.toSet());
            checkOutsourcingEntries(outsourcingIds, command);
            returnSourceIds.addAll(outsourcingIds);
        }
        checkReturnEntries(returnSourceIds, command);
    }

    /**
     * 与采购实际级联一致，纳入原订单、合并母单及全部子单的入库。
     */
    private Set<Long> expandPurchases(List<BizPurchaseOrderBase> purchases) {
        Set<Long> ids = purchases.stream().map(BizPurchaseOrderBase::getOrderId).collect(Collectors.toSet());
        Set<Long> masterIds = purchases.stream()
                .filter(purchase -> Boolean.TRUE.equals(purchase.getSubBill()))
                .map(BizPurchaseOrderBase::getMasterOrderId).filter(JHLongUtil::isNotNullOrZero).collect(Collectors.toSet());
        purchases.stream().filter(purchase -> BizSourceBillTypeEnum.MERGE.getValue().equals(purchase.getSaleOrderType()))
                .map(BizPurchaseOrderBase::getOrderId).forEach(masterIds::add);
        if (!masterIds.isEmpty()) {
            ids.addAll(masterIds);
            purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                            .in(BizPurchaseOrderBase::getMasterOrderId, masterIds)).stream()
                    .map(BizPurchaseOrderBase::getOrderId).forEach(ids::add);
        }
        return ids;
    }

    private void checkStandardEntries(Set<Long> sourceIds, EntryCancelCheckCommand command) {
        if (sourceIds.isEmpty()) {
            return;
        }
        List<WmsEntryBase> entries = entryService.list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getSourceBillId, sourceIds)
                .eq(WmsEntryBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (entries.isEmpty()) {
            return;
        }
        // 2. 产品行一次批量加载；按原实收批次查询，不按当前专项/公共归属筛选。
        Map<Long, List<EntryProductCheckItem>> products = entryProductService.list(new LambdaQueryWrapper<WmsEntryProduct>()
                        .in(WmsEntryProduct::getOrderId, entries.stream().map(WmsEntryBase::getEntryId).toList())).stream()
                .collect(Collectors.groupingBy(WmsEntryProduct::getOrderId, Collectors.mapping(
                        product -> new EntryProductCheckItem(product.getId(), product.getWarehouseEntryCount()), Collectors.toList())));
        for (WmsEntryBase entry : entries) {
            inventoryQueryService.check(new EntryInventoryCheckContext(entry.getOrgId(), BizSourceBillTypeEnum.ENTRY_SHEET.getValue(),
                    entry.getEntryId(), entry.getBillCode(), entry.getPreparedBy(), requiredProducts(products, entry.getEntryId()), command));
        }
    }

    private void checkProductionEntries(Set<Long> sourceIds, EntryCancelCheckCommand command) {
        if (sourceIds.isEmpty()) {
            return;
        }
        List<PmProductionEntry> entries = productionEntryService.list(new LambdaQueryWrapper<PmProductionEntry>()
                .in(PmProductionEntry::getSourceBillId, sourceIds)
                .eq(PmProductionEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (entries.isEmpty()) {
            return;
        }
        Map<Long, List<EntryProductCheckItem>> products = productionEntryProductService.list(
                        new LambdaQueryWrapper<PmProductionEntryProduct>()
                                .in(PmProductionEntryProduct::getOrderId, entries.stream().map(PmProductionEntry::getEntryId).toList()))
                .stream().collect(Collectors.groupingBy(PmProductionEntryProduct::getOrderId, Collectors.mapping(
                        product -> new EntryProductCheckItem(product.getId(), product.getEntryCount()), Collectors.toList())));
        for (PmProductionEntry entry : entries) {
            inventoryQueryService.check(new EntryInventoryCheckContext(entry.getOrgId(),
                    BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(), entry.getEntryId(), entry.getBillCode(),
                    entry.getPreparedBy(), requiredProducts(products, entry.getEntryId()), command));
        }
    }

    private void checkOutsourcingEntries(Set<Long> sourceIds, EntryCancelCheckCommand command) {
        if (sourceIds.isEmpty()) {
            return;
        }
        List<PmOutsourcingEntry> entries = outsourcingEntryService.list(new LambdaQueryWrapper<PmOutsourcingEntry>()
                .in(PmOutsourcingEntry::getSourceBillId, sourceIds)
                .eq(PmOutsourcingEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (entries.isEmpty()) {
            return;
        }
        Map<Long, List<EntryProductCheckItem>> products = outsourcingEntryProductService.list(
                        new LambdaQueryWrapper<PmOutsourcingEntryProduct>()
                                .in(PmOutsourcingEntryProduct::getOrderId, entries.stream().map(PmOutsourcingEntry::getEntryId).toList()))
                .stream().collect(Collectors.groupingBy(PmOutsourcingEntryProduct::getOrderId, Collectors.mapping(
                        product -> new EntryProductCheckItem(product.getId(), product.getEntryCount()), Collectors.toList())));
        for (PmOutsourcingEntry entry : entries) {
            inventoryQueryService.check(new EntryInventoryCheckContext(entry.getOrgId(),
                    BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue(), entry.getEntryId(), entry.getBillCode(),
                    entry.getPreparedBy(), requiredProducts(products, entry.getEntryId()), command));
        }
    }

    private void checkReturnEntries(Set<Long> sourceIds, EntryCancelCheckCommand command) {
        if (sourceIds.isEmpty()) {
            return;
        }
        List<PmProductionReturnEntry> entries = returnEntryService.list(new LambdaQueryWrapper<PmProductionReturnEntry>()
                .in(PmProductionReturnEntry::getSourceBillId, sourceIds)
                .eq(PmProductionReturnEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (entries.isEmpty()) {
            return;
        }
        Map<Long, List<EntryProductCheckItem>> products = returnEntryProductService.list(
                        new LambdaQueryWrapper<PmProductionReturnEntryProduct>()
                                .in(PmProductionReturnEntryProduct::getOrderId, entries.stream().map(PmProductionReturnEntry::getEntryId).toList()))
                .stream().collect(Collectors.groupingBy(PmProductionReturnEntryProduct::getOrderId, Collectors.mapping(
                        product -> new EntryProductCheckItem(product.getId(), product.getEntryCount()), Collectors.toList())));
        for (PmProductionReturnEntry entry : entries) {
            inventoryQueryService.check(new EntryInventoryCheckContext(entry.getOrgId(),
                    BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue(), entry.getEntryId(), entry.getBillCode(),
                    entry.getPreparedBy(), requiredProducts(products, entry.getEntryId()), command), true);
        }
    }

    private List<EntryProductCheckItem> requiredProducts(Map<Long, List<EntryProductCheckItem>> products, Long entryId) {
        List<EntryProductCheckItem> items = products.get(entryId);
        if (items == null || items.isEmpty()) {
            throw new ServiceException(WmsErrorCode.ENTRY_RECEIPT_NOT_FOUND);
        }
        return items;
    }
}
