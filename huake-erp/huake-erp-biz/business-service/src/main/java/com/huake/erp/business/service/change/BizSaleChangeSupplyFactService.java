package com.huake.erp.business.service.change;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.entity.BizFactoryInvoiceProduct;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.internal.model.SaleChangeEntryLine;
import com.huake.erp.business.internal.model.SaleChangeSupplyFacts;
import com.huake.erp.business.internal.model.SaleChangeSupplyLine;
import com.huake.erp.business.service.BizFactoryInvoiceOrderService;
import com.huake.erp.business.service.BizFactoryInvoiceProductService;
import com.huake.erp.business.service.BizProductionOrderBaseService;
import com.huake.erp.business.service.BizProductionOrderProductService;
import com.huake.erp.business.service.BizPurchaseOrderProductService;
import com.huake.erp.business.service.BizPurchaseQueryService;
import com.huake.erp.business.service.supply.BizSupplyPlanProductService;
import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingEntryProduct;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingOrderProduct;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.entity.PmProductionEntryProduct;
import com.huake.erp.pm.service.PmOutsourcingEntryProductService;
import com.huake.erp.pm.service.PmOutsourcingEntryService;
import com.huake.erp.pm.service.PmOutsourcingOrderProductService;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
import com.huake.erp.pm.service.PmProductionEntryProductService;
import com.huake.erp.pm.service.PmProductionEntryService;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.service.WmsEntryBaseService;
import com.huake.erp.wms.service.WmsEntryProductService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 一次批量加载销售数量变更的本地来源，不按SKU或单据逐条查询。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class BizSaleChangeSupplyFactService {

    @Resource
    private BizSupplyPlanService planService;
    @Resource
    private BizSupplyPlanProductService planProductService;
    @Resource
    private BizPurchaseQueryService purchaseService;
    @Resource
    private BizPurchaseOrderProductService purchaseProductService;
    @Resource
    private BizProductionOrderBaseService productionService;
    @Resource
    private BizProductionOrderProductService productionProductService;
    @Resource
    private PmOutsourcingOrderService outsourcingService;
    @Resource
    private PmOutsourcingOrderProductService outsourcingProductService;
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
    private BizFactoryInvoiceOrderService factoryService;
    @Resource
    private BizFactoryInvoiceProductService factoryProductService;

    /**
     * 根据已核对的销售订单ID和类型，在当前组织内批量查询供货计划、采购生产委外订单、工厂发货单和入库单。
     *
     * @param saleType 原销售订单类型
     * @param saleId 原销售订单ID
     * @return ERP供货和入库数据；实际库存处理是否成功仍需核对原任务和WMS结果
     * @throws ServiceException 销售订单类型或ID不合法时拒绝查询
     */
    public SaleChangeSupplyFacts load(Integer saleType, Long saleId) {
        if (!JHLongUtil.isNotNullOrZero(saleId) || saleId <= 0
                || (!BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(saleType)
                && !BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(saleType))) {
            throw inconsistent(saleId, "销售来源身份非法");
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.debug("开始查询销售关联的ERP供货和入库数据，saleType={}，saleId={}", saleType, saleId);
        // 1. 按销售类型、销售订单ID和当前组织查询供货计划，执行中及已完成计划均参与计算。
        List<BizSupplyPlanBase> plans = planService.list(new LambdaQueryWrapper<BizSupplyPlanBase>()
                .eq(BizSupplyPlanBase::getSourceOrderId, saleId).eq(BizSupplyPlanBase::getSourceOrderType, saleType)
                .eq(BizSupplyPlanBase::getOrgId, simpleUser.getOrgId())
                .ne(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .orderByAsc(BizSupplyPlanBase::getSubmitDate, BizSupplyPlanBase::getId));
        List<Long> planIds = plans.stream().map(BizSupplyPlanBase::getId).toList();
        List<BizSupplyPlanProduct> products = planProductService.listBySupplyPlanIdList(planIds);
        // 2. 分别批量读取采购、生产和委外订单，保留原产品行ID，不能因SKU相同就只取第一条。
        List<SaleChangeSupplyLine> supplies = new ArrayList<>();
        List<BizPurchaseOrderBase> purchases = loadPurchase(saleType, saleId, supplies);
        loadProduction(saleType, saleId, supplies);
        loadOutsourcing(saleType, saleId, supplies);
        List<SaleChangeEntryLine> entries = new ArrayList<>();
        loadPurchaseEntries(purchases, entries);
        loadProductionEntries(supplies, entries);
        loadOutsourcingEntries(supplies, entries);
        // 3. 按全部相关采购订单批量查询工厂发货单，以工厂单自身状态判断是否已完成；完成单不修改。
        List<Long> purchaseIds = purchases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        List<BizFactoryInvoiceOrder> factories = purchaseIds.isEmpty() ? List.of()
                : factoryService.list(new LambdaQueryWrapper<BizFactoryInvoiceOrder>()
                .in(BizFactoryInvoiceOrder::getSourceOrderId, purchaseIds)
                .eq(BizFactoryInvoiceOrder::getOrgId, simpleUser.getOrgId()));
        List<Long> noticeIds = factories.stream().map(BizFactoryInvoiceOrder::getNoticeId).toList();
        List<BizFactoryInvoiceProduct> factoryProducts = noticeIds.isEmpty() ? List.of()
                : factoryProductService.list(new LambdaQueryWrapper<BizFactoryInvoiceProduct>()
                .in(BizFactoryInvoiceProduct::getNoticeId, noticeIds));
        log.debug("销售关联供货计划、供货订单、入库及工厂发货数据查询完成，saleId={}，planCount={}，sourceCount={}，entryLineCount={}，factoryCount={}",
                saleId, plans.size(), supplies.size(), entries.size(), factories.size());
        return new SaleChangeSupplyFacts(plans, products, supplies, entries, factories, factoryProducts);
    }

    private List<BizPurchaseOrderBase> loadPurchase(Integer saleType, Long saleId, List<SaleChangeSupplyLine> result) {
        List<BizPurchaseOrderBase> bases = purchaseService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                .eq(BizPurchaseOrderBase::getSaleOrderId, saleId).eq(BizPurchaseOrderBase::getSaleOrderType, saleType)
                .eq(BizPurchaseOrderBase::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .ne(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        Map<Long, BizPurchaseOrderBase> byId = bases.stream()
                .collect(Collectors.toMap(BizPurchaseOrderBase::getOrderId, Function.identity()));
        List<BizPurchaseOrderProduct> products = purchaseProductService.findProductByOrderIds(new ArrayList<>(byId.keySet()));
        for (BizPurchaseOrderProduct product : products) {
            BizPurchaseOrderBase base = byId.get(product.getPurchaseId());
            Long planId = BizSourceBillTypeEnum.SUPPLY_PLAN.getValue().equals(base.getSourceOrderType())
                    ? base.getSourceOrderId() : null;
            result.add(new SaleChangeSupplyLine(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), base.getOrderId(), planId,
                    product.getId(), product.getSpuSnapshotId(), product.getSkuSnapshotId(), 1, product.getSaleNum()));
        }
        return bases;
    }

    private void loadProduction(Integer saleType, Long saleId, List<SaleChangeSupplyLine> result) {
        List<BizProductionOrderBase> bases = productionService.list(new LambdaQueryWrapper<BizProductionOrderBase>()
                .eq(BizProductionOrderBase::getSaleId, saleId).eq(BizProductionOrderBase::getSaleType, saleType)
                .eq(BizProductionOrderBase::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .ne(BizProductionOrderBase::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        Map<Long, BizProductionOrderBase> byId = bases.stream()
                .collect(Collectors.toMap(BizProductionOrderBase::getId, Function.identity()));
        List<BizProductionOrderProduct> products = byId.isEmpty() ? List.of()
                : productionProductService.list(new LambdaQueryWrapper<BizProductionOrderProduct>()
                .in(BizProductionOrderProduct::getOrderId, byId.keySet()));
        for (BizProductionOrderProduct product : products) {
            BizProductionOrderBase base = byId.get(product.getOrderId());
            result.add(new SaleChangeSupplyLine(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(), base.getId(),
                    base.getSourceOrderId(), product.getId(), product.getSpuSnapshotId(), product.getSkuSnapshotId(),
                    2, product.getSaleNum()));
        }
    }

    private void loadOutsourcing(Integer saleType, Long saleId, List<SaleChangeSupplyLine> result) {
        List<PmOutsourcingOrder> bases = outsourcingService.list(new LambdaQueryWrapper<PmOutsourcingOrder>()
                .eq(PmOutsourcingOrder::getSaleId, saleId).eq(PmOutsourcingOrder::getSaleType, saleType)
                .eq(PmOutsourcingOrder::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .ne(PmOutsourcingOrder::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        Map<Long, PmOutsourcingOrder> byId = bases.stream()
                .collect(Collectors.toMap(PmOutsourcingOrder::getOrderId, Function.identity()));
        List<PmOutsourcingOrderProduct> products = byId.isEmpty() ? List.of()
                : outsourcingProductService.list(new LambdaQueryWrapper<PmOutsourcingOrderProduct>()
                .in(PmOutsourcingOrderProduct::getOrderId, byId.keySet()));
        for (PmOutsourcingOrderProduct product : products) {
            PmOutsourcingOrder base = byId.get(product.getOrderId());
            Long planId = BizSourceBillTypeEnum.SUPPLY_PLAN.getValue().equals(base.getSourceOrderType())
                    ? base.getSourceOrderId() : null;
            result.add(new SaleChangeSupplyLine(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), base.getOrderId(),
                    planId, product.getProductId(), product.getSpuSnapshotId(), product.getSkuSnapshotId(), 5, product.getSaleNum()));
        }
    }

    private void loadPurchaseEntries(List<BizPurchaseOrderBase> purchases, List<SaleChangeEntryLine> result) {
        if (purchases.isEmpty()) {
            return;
        }
        List<WmsEntryBase> bases = entryService.list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getSourceBillId, purchases.stream().map(BizPurchaseOrderBase::getOrderId).toList())
                .eq(WmsEntryBase::getSourceBillType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())
                .eq(WmsEntryBase::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .ne(WmsEntryBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        Map<Long, WmsEntryBase> byId = bases.stream().collect(Collectors.toMap(WmsEntryBase::getEntryId, Function.identity()));
        List<WmsEntryProduct> products = byId.isEmpty() ? List.of()
                : entryProductService.list(new LambdaQueryWrapper<WmsEntryProduct>().in(WmsEntryProduct::getOrderId, byId.keySet()));
        for (WmsEntryProduct product : products) {
            WmsEntryBase base = byId.get(product.getOrderId());
            result.add(new SaleChangeEntryLine(BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), base.getEntryId(),
                    base.getSourceBillType(), base.getSourceBillId(), product.getId(), product.getSpuSnapshotId(),
                    product.getSkuSnapshotId(), product.getNeedFreezeNum(), base.getBillStatus(), base.getNoticeId(),
                    base.getIsFactoryDirect(), product.getSourceEntryProductId(), product.getUnEntryCount(),
                    product.getWarehouseEntryCount(), base.getCreateTime()));
        }
    }

    private void loadProductionEntries(List<SaleChangeSupplyLine> supplies, List<SaleChangeEntryLine> result) {
        List<Long> ids = supplies.stream().filter(source -> source.stockUpType() == 2)
                .map(SaleChangeSupplyLine::orderId).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        List<PmProductionEntry> bases = productionEntryService.list(new LambdaQueryWrapper<PmProductionEntry>()
                .in(PmProductionEntry::getSourceBillId, ids)
                .eq(PmProductionEntry::getSourceBillType, BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue())
                .eq(PmProductionEntry::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .ne(PmProductionEntry::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        Map<Long, PmProductionEntry> byId = bases.stream()
                .collect(Collectors.toMap(PmProductionEntry::getEntryId, Function.identity()));
        List<PmProductionEntryProduct> products = byId.isEmpty() ? List.of()
                : productionEntryProductService.list(new LambdaQueryWrapper<PmProductionEntryProduct>()
                .in(PmProductionEntryProduct::getOrderId, byId.keySet()));
        for (PmProductionEntryProduct product : products) {
            PmProductionEntry base = byId.get(product.getOrderId());
            result.add(new SaleChangeEntryLine(BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(), base.getEntryId(),
                    base.getSourceBillType(), base.getSourceBillId(), product.getId(), product.getSpuSnapshotId(),
                    product.getSkuSnapshotId(), product.getNeedFreezeNum(), base.getBillStatus(), null, false,
                    product.getSourceEntryProductId(), product.getUnEntryCount(), product.getEntryCount(), base.getCreateTime()));
        }
    }

    private void loadOutsourcingEntries(List<SaleChangeSupplyLine> supplies, List<SaleChangeEntryLine> result) {
        List<Long> ids = supplies.stream().filter(source -> source.stockUpType() == 5)
                .map(SaleChangeSupplyLine::orderId).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        List<PmOutsourcingEntry> bases = outsourcingEntryService.list(new LambdaQueryWrapper<PmOutsourcingEntry>()
                .in(PmOutsourcingEntry::getSourceBillId, ids)
                .eq(PmOutsourcingEntry::getSourceBillType, BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue())
                .eq(PmOutsourcingEntry::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .ne(PmOutsourcingEntry::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        Map<Long, PmOutsourcingEntry> byId = bases.stream()
                .collect(Collectors.toMap(PmOutsourcingEntry::getEntryId, Function.identity()));
        List<PmOutsourcingEntryProduct> products = byId.isEmpty() ? List.of()
                : outsourcingEntryProductService.list(new LambdaQueryWrapper<PmOutsourcingEntryProduct>()
                .in(PmOutsourcingEntryProduct::getOrderId, byId.keySet()));
        for (PmOutsourcingEntryProduct product : products) {
            PmOutsourcingEntry base = byId.get(product.getOrderId());
            result.add(new SaleChangeEntryLine(BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue(), base.getEntryId(),
                    base.getSourceBillType(), base.getSourceBillId(), product.getId(), product.getSpuSnapshotId(),
                    product.getSkuSnapshotId(), product.getNeedFreezeNum(), base.getBillStatus(), null, false,
                    product.getSourceEntryProductId(), product.getUnEntryCount(), product.getEntryCount(), base.getCreateTime()));
        }
    }

    private ServiceException inconsistent(Object id, String reason) {
        ServiceException exception = new ServiceException(CommonErrorCode.OPERATION_ERROR);
        exception.initCause(new IllegalStateException("销售变更处理异常，id=" + id + "，reason=" + reason));
        return exception;
    }
}
