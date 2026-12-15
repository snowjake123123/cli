package com.huake.erp.business.service.change;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.internal.model.SaleChangeQuantityExecution;
import com.huake.erp.business.internal.model.SaleChangeQuantityGroup;
import com.huake.erp.business.internal.model.SaleChangeQuantityTarget;
import com.huake.erp.business.internal.model.SaleChangeShipmentPlan;
import com.huake.erp.business.internal.model.SaleChangeShipmentFloor;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProductSku;
import com.huake.erp.wms.service.WmsOutboundDeliveryProductService;
import com.huake.erp.wms.service.WmsOutboundDeliveryProductSkuService;
import com.huake.erp.wms.service.WmsInvoiceProductService;
import com.huake.erp.wms.service.WmsInvoiceService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

/**
 * 计算销售减量后的出运数量，只修改未完成普通发货部分，保留直发及已出库数量。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class BizSaleChangeShipmentService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    @Resource
    private WmsInvoiceService invoiceService;
    @Resource
    private WmsInvoiceProductService productService;
    @Resource
    private BizSaleChangeShipmentChildService childService;
    @Resource
    private WmsOutboundDeliveryProductService outboundProductService;
    @Resource
    private WmsOutboundDeliveryProductSkuService outboundSkuService;

    /**
     * 查询本销售订单的全部出运计划单，不处理售后补发或合并出运单。
     *
     * @param saleType 销售类型
     * @param saleId 原销售订单ID
     * @return 有效出运头
     */
    public List<WmsInvoiceBase> invoices(Integer saleType, Long saleId) {
        List<WmsInvoiceBase> rows = invoiceService.list(new LambdaQueryWrapper<WmsInvoiceBase>()
                .eq(WmsInvoiceBase::getSourceOrderType, saleType).eq(WmsInvoiceBase::getSourceOrderId, saleId)
                .eq(WmsInvoiceBase::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .ne(WmsInvoiceBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        if (rows.stream().anyMatch(row -> Boolean.TRUE.equals(row.getIsMerged()))) {
            throw inconsistent(saleId, "合并出运不支持销售数量变更");
        }
        return rows;
    }

    /**
     * 登记数量变更任务前，计算出运、拣配和出库的最终数量，并确定需要取消的审批。
     *
     * @param execution 已核对供货、入库及出库数据的执行方案
     * @param planSkus 已计算的供货计划SKU最终数量
     * @return 原产品行或SKU行变更后的最终数量
     */
    public SaleChangeShipmentPlan freeze(SaleChangeQuantityExecution execution, List<BizSupplyPlanProductSku> planSkus) {
        // 1. 根据受影响销售产品的原快照查询出运明细，按SKU和备货方式计算可发数量。
        List<WmsInvoiceBase> invoices = invoices(execution.sale().getReservationBillType(), execution.sale().getReservationBillId());
        if (invoices.isEmpty()) {
            return new SaleChangeShipmentPlan(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                    Map.of(), List.of(), List.of(), List.of());
        }
        List<WmsInvoiceProduct> products = productService.queryByOrderIdsForRebuild(
                invoices.stream().map(WmsInvoiceBase::getInvoiceId).toList()).stream()
                .filter(row -> execution.saleLinesBySnapshot().containsKey(row.getSpuSnapshotId())).toList();
        Map<Long, WmsInvoiceBase> heads = invoices.stream().collect(Collectors.toMap(WmsInvoiceBase::getInvoiceId, Function.identity()));
        Map<String, SaleChangeQuantityTarget> budgets = budgets(execution, planSkus);
        Map<String, SaleChangeQuantityTarget> originalBudgets = budgets(execution, List.of());
        Map<String, List<WmsInvoiceProductSku>> buckets = new LinkedHashMap<>();
        Map<Long, WmsInvoiceProduct> parents = new HashMap<>();
        for (WmsInvoiceProduct product : products) {
            for (WmsInvoiceProductSku sku : product.getSkuList()) {
                String key = key(product.getSpuSnapshotId(), sku.getSkuSnapshotId(), sku.getStockUp());
                if (!budgets.containsKey(key)) {
                    throw inconsistent(sku.getInvoiceProductSkuId(), "受影响出运SKU缺少已提交计划预算");
                }
                buckets.computeIfAbsent(key, ignored -> new ArrayList<>()).add(sku);
                parents.put(sku.getInvoiceProductSkuId(), product);
            }
        }
        // 2. 先保留已出库和已完成直发数量，再计算可减少数量及需取消的审批。
        Map<String, SaleChangeShipmentFloor> floors = executionFloors(execution, products, invoices);
        Map<String, SaleChangeQuantityTarget> unplanned = unplannedProtection(execution, products, floors);
        List<WmsInvoiceProductSku> targets = new ArrayList<>();
        buckets.forEach((key, rows) -> {
            SaleChangeQuantityTarget reserved = unplanned.getOrDefault(key, new SaleChangeQuantityTarget(0L, ZERO, ZERO));
            List<WmsInvoiceProductSku> normalized = normalizeCategories(rows, originalBudgets.get(key), reserved, parents, heads, floors);
            targets.addAll(reduce(normalized, budgets.get(key), reserved, parents, heads, floors));
        });
        Map<Integer, List<Long>> approvals = new HashMap<>();
        Map<Long, WmsInvoiceProductSku> originals = buckets.values().stream().flatMap(List::stream)
                .collect(Collectors.toMap(WmsInvoiceProductSku::getInvoiceProductSkuId, Function.identity()));
        List<Long> pending = targets.stream().filter(row -> {
            WmsInvoiceProductSku old = originals.get(row.getInvoiceProductSkuId());
            return q(row.getNormalQuantity()).compareTo(q(old.getNormalQuantity())) != 0
                    || q(row.getGiveawayQuantity()).compareTo(q(old.getGiveawayQuantity())) != 0;
        }).map(row -> parents.get(row.getInvoiceProductSkuId()).getSourceInvoiceId())
                .distinct().filter(id -> Objects.equals(heads.get(id).getFlowState(), PcsFlowStateEnum.PENDING.getCode())).toList();
        if (!pending.isEmpty()) {
            approvals.put(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), pending);
        }
        SaleChangeShipmentPlan plan = new SaleChangeShipmentPlan(invoices, products, targets,
                List.of(), List.of(), List.of(), List.of(), approvals, List.of(), List.of(), List.of());
        log.info("销售变更后的各出运SKU数量已计算完成，saleId={}，skuCount={}", execution.sale().getReservationBillId(), targets.size());
        return childService.freeze(plan, execution);
    }

    /**
     * 只汇总已提交供货计划中的本批供货数量；草稿里重复保存的整单数量不再计入。
     */
    private Map<String, SaleChangeQuantityTarget> budgets(SaleChangeQuantityExecution execution,
                                                        List<BizSupplyPlanProductSku> planSkus) {
        Map<Long, BizSupplyPlanProductSku> targets = planSkus.stream()
                .collect(Collectors.toMap(BizSupplyPlanProductSku::getProductSkuId, Function.identity()));
        Map<Long, Integer> states = execution.facts().supply().plans().stream()
                .collect(Collectors.toMap(row -> row.getId(), row -> row.getStatus()));
        Map<String, SaleChangeQuantityTarget> result = new HashMap<>();
        for (BizSupplyPlanProduct product : execution.facts().supply().products()) {
            if (!Objects.equals(states.get(product.getSupplyPlanId()), BizOrderStatusEnum.EXECUTE.getValue())
                    && !Objects.equals(states.get(product.getSupplyPlanId()), BizOrderStatusEnum.COMPLETED.getValue())) {
                continue;
            }
            for (BizSupplyPlanProductSku old : product.getSkuList()) {
                BizSupplyPlanProductSku row = targets.getOrDefault(old.getProductSkuId(), old);
                String key = key(product.getSpuSnapshotId(), old.getSkuSnapshotId(), old.getStockUp());
                SaleChangeQuantityTarget previous = result.getOrDefault(key, new SaleChangeQuantityTarget(0L, ZERO, ZERO));
                result.put(key, new SaleChangeQuantityTarget(0L, previous.firstQuantity().add(q(row.getSkuNormalQuantity())),
                        previous.secondQuantity().add(q(row.getSkuGiveawayQuantity()))));
            }
        }
        return result;
    }

    /**
     * 已完成直发即使尚未安排出运，也必须保留相应标品或赠品数量，不能拿来安排普通发货。
     */
    private Map<String, SaleChangeQuantityTarget> unplannedProtection(SaleChangeQuantityExecution execution,
            List<WmsInvoiceProduct> products, Map<String, SaleChangeShipmentFloor> floors) {
        Map<Long, SaleChangeQuantityGroup> groups = execution.facts().groups().stream()
                .collect(Collectors.toMap(SaleChangeQuantityGroup::productSkuId, Function.identity()));
        Map<String, SaleChangeQuantityTarget> result = new HashMap<>();
        execution.facts().supply().products().forEach(product -> product.getSkuList().forEach(sku -> {
            SaleChangeQuantityGroup group = groups.get(sku.getProductSkuId());
            if (group == null) {
                return;
            }
            BigDecimal pending = group.directQuantity().subtract(group.directOutboundQuantity());
            BigDecimal normal = pending.min(group.normalQuantity().subtract(group.normalOutboundQuantity()));
            String key = key(product.getSpuSnapshotId(), sku.getSkuSnapshotId(), sku.getStockUp());
            SaleChangeQuantityTarget old = result.getOrDefault(key, new SaleChangeQuantityTarget(0L, ZERO, ZERO));
            result.put(key, new SaleChangeQuantityTarget(0L,
                    old.firstQuantity().add(group.normalOutboundQuantity()).add(normal),
                    old.secondQuantity().add(group.giveawayOutboundQuantity()).add(pending.subtract(normal))));
        }));
        products.forEach(product -> product.getSkuList().forEach(sku -> {
            String key = key(product.getSpuSnapshotId(), sku.getSkuSnapshotId(), sku.getStockUp());
            SaleChangeShipmentFloor floor = floors.get(shipmentKey(product, sku));
            SaleChangeQuantityTarget old = result.getOrDefault(key, new SaleChangeQuantityTarget(0L, ZERO, ZERO));
            result.put(key, new SaleChangeQuantityTarget(0L,
                    old.firstQuantity().subtract(floor.normal()), old.secondQuantity().subtract(floor.giveaway())));
        }));
        result.replaceAll((key, row) -> new SaleChangeQuantityTarget(0L,
                row.firstQuantity().max(ZERO), row.secondQuantity().max(ZERO)));
        return result;
    }

    /**
     * 按原出运产品、SKU和备货方式汇总分配及出库数据，再扣除本任务已确定要取消的分配数量。
     */
    private Map<String, SaleChangeShipmentFloor> executionFloors(SaleChangeQuantityExecution execution,
                                                                List<WmsInvoiceProduct> products,
                                                                List<WmsInvoiceBase> invoices) {
        Set<Long> completedInvoiceIds = invoices.stream()
                .filter(row -> Objects.equals(row.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .map(WmsInvoiceBase::getInvoiceId).collect(Collectors.toSet());
        Set<Long> completedProductIds = products.stream()
                .filter(row -> completedInvoiceIds.contains(row.getSourceInvoiceId()))
                .map(WmsInvoiceProduct::getInvoiceProductId).collect(Collectors.toSet());
        Map<String, SaleChangeQuantityTarget> categories = outboundCategories(execution, completedProductIds);
        useCompletedCategories(categories, execution, products, invoices);
        Map<Long, BigDecimal> cancelled = new HashMap<>();
        execution.actions().allocations().forEach(request -> request.getCancelItems().forEach(item ->
                cancelled.merge(item.getAllocationDetailId(), item.getCancelQuantity(), BigDecimal::add)));
        Map<String, BigDecimal> directOutbound = new HashMap<>();
        Map<String, BigDecimal> pending = new HashMap<>();
        Map<String, BigDecimal> reductions = new HashMap<>();
        Map<Long, BigDecimal> used = new HashMap<>();
        for (OutboundExecutionInventoryRespDto fact : execution.facts().outbound()) {
            if (fact.getAllocationExecutionBill() == null || fact.getAllocationExecutionLineId() == null
                    || !Objects.equals(fact.getAllocationExecutionBill().getExecutionBillType(),
                    BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())) {
                throw inconsistent(fact.getAllocationDetailId(), "分配缺少原出运身份");
            }
            String key = fact.getAllocationExecutionLineId() + ":" + fact.getSkuPdId() + ":" + fact.getStockUpType();
            if (Objects.equals(fact.getWarehouseType(), 4)) {
                directOutbound.merge(key, q(fact.getOutboundQty()), BigDecimal::add);
            } else {
                BigDecimal stage = q(fact.getUnpickedQty()).add(q(fact.getPickedPendingQty()));
                BigDecimal cancel = cancelled.getOrDefault(fact.getAllocationDetailId(), ZERO)
                        .subtract(used.getOrDefault(fact.getAllocationDetailId(), ZERO)).max(ZERO).min(stage);
                used.merge(fact.getAllocationDetailId(), cancel, BigDecimal::add);
                pending.merge(key, stage.subtract(cancel), BigDecimal::add);
                reductions.merge(key, cancel, BigDecimal::add);
            }
        }
        Map<String, SaleChangeShipmentFloor> result = new HashMap<>();
        products.forEach(parent -> parent.getSkuList().forEach(row -> {
            String key = parent.getInvoiceProductId() + ":" + row.getSkuPdId() + ":" + row.getStockUp();
            SaleChangeQuantityTarget outbound = categories.getOrDefault(key, new SaleChangeQuantityTarget(0L, ZERO, ZERO));
            BigDecimal unshipped = q(row.getDirectDeliveryNum()).subtract(directOutbound.getOrDefault(key, ZERO));
            BigDecimal availableNormal = q(row.getNormalQuantity()).subtract(outbound.firstQuantity());
            BigDecimal availableGiveaway = q(row.getGiveawayQuantity()).subtract(outbound.secondQuantity());
            if (unshipped.signum() < 0 || availableNormal.signum() < 0 || availableGiveaway.signum() < 0
                    || unshipped.compareTo(availableNormal.add(availableGiveaway)) > 0) {
                throw inconsistent(row.getInvoiceProductSkuId(), "出运直发及出库类别未核平");
            }
            BigDecimal normal = outbound.firstQuantity().add(unshipped.min(availableNormal));
            BigDecimal giveaway = outbound.secondQuantity().add(unshipped.subtract(unshipped.min(availableNormal)));
            result.put(key, new SaleChangeShipmentFloor(normal, giveaway,
                    normal.add(giveaway).add(pending.getOrDefault(key, ZERO)), reductions.getOrDefault(key, ZERO)));
        }));
        return result;
    }

    /**
     * 已完成出运的标品、赠品数量取此前保存的供货计划分配结果；先与WMS未被冲销的出库总量核对。
     */
    private void useCompletedCategories(Map<String, SaleChangeQuantityTarget> categories,
                                        SaleChangeQuantityExecution execution,
                                        List<WmsInvoiceProduct> products, List<WmsInvoiceBase> invoices) {
        var completed = invoices.stream()
                .filter(row -> Objects.equals(row.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .map(WmsInvoiceBase::getInvoiceId).collect(Collectors.toSet());
        Map<String, BigDecimal> actualBySourceSku = new HashMap<>();
        for (OutboundExecutionInventoryRespDto fact : execution.facts().outbound()) {
            BigDecimal outbound = q(fact.getOutboundQty());
            if (outbound.signum() > 0) {
                String key = fact.getAllocationExecutionLineId() + ":" + fact.getSkuPdId() + ":"
                        + fact.getStockUpType();
                actualBySourceSku.merge(key, outbound, BigDecimal::add);
            }
        }
        for (WmsInvoiceProduct product : products) {
            if (!completed.contains(product.getSourceInvoiceId())) {
                continue;
            }
            for (WmsInvoiceProductSku sku : product.getSkuList()) {
                String key = product.getInvoiceProductId() + ":" + sku.getSkuPdId() + ":" + sku.getStockUp();
                BigDecimal normal = q(sku.getNormalQuantity());
                BigDecimal giveaway = q(sku.getGiveawayQuantity());
                if (normal.add(giveaway).compareTo(actualBySourceSku.getOrDefault(key, ZERO)) != 0) {
                    throw inconsistent(sku.getInvoiceProductSkuId(), "完成出运类别与WMS有效出库总量不符");
                }
                categories.put(key, new SaleChangeQuantityTarget(0L, normal, giveaway));
            }
        }
    }

    /**
     * 先按原出库明细与WMS核对未被冲销的出库总量；已完成出运的标品、赠品分类取供货计划分配结果。
     */
    private Map<String, SaleChangeQuantityTarget> outboundCategories(SaleChangeQuantityExecution execution,
                                                                     Set<Long> completedProductIds) {
        List<OutboundExecutionInventoryRespDto> shipped = execution.facts().outbound().stream()
                .filter(row -> q(row.getOutboundQty()).signum() > 0).toList();
        if (shipped.isEmpty()) {
            return new HashMap<>();
        }
        Map<String, List<OutboundExecutionInventoryRespDto>> byLine = shipped.stream()
                .collect(Collectors.groupingBy(row -> row.getExecutionLineId() + ":" + row.getSkuPdId()));
        List<Long> ids = shipped.stream().map(row -> row.getExecutionBill().getExecutionBillId()).distinct().toList();
        List<Long> productIds = outboundProductService.listByBillIds(ids).stream()
                .map(row -> row.getOutboundDeliveryProductId()).toList();
        List<WmsOutboundDeliveryProductSku> rows = productIds.isEmpty() ? List.of()
                : outboundSkuService.selectSkuByProductIds(productIds);
        Map<String, WmsOutboundDeliveryProductSku> bySku = rows.stream().collect(Collectors.toMap(
                row -> row.getOutboundDeliveryProductId() + ":" + row.getSkuPdId(), Function.identity()));
        Map<String, SaleChangeQuantityTarget> result = new HashMap<>();
        byLine.forEach((key, facts) -> {
            WmsOutboundDeliveryProductSku row = bySku.get(key);
            BigDecimal total = facts.stream().map(fact -> q(fact.getOutboundQty())).reduce(ZERO, BigDecimal::add);
            List<String> destinations = facts.stream().map(fact -> fact.getAllocationExecutionLineId() + ":"
                    + fact.getSkuPdId() + ":" + fact.getStockUpType()).distinct().toList();
            if (row == null || q(row.getNormalQuantity()).add(q(row.getGiveawayQuantity())).compareTo(total) != 0) {
                throw inconsistent(key, "有效出库不能唯一关联原出运类别");
            }
            // 完成出运分类已有持久化结果，先核对总量，再由原出运SKU行核对各备货来源。
            if (facts.stream().allMatch(fact -> completedProductIds.contains(fact.getAllocationExecutionLineId()))) {
                return;
            }
            if (destinations.size() != 1) {
                throw inconsistent(key, "有效出库不能唯一关联原出运类别");
            }
            SaleChangeQuantityTarget old = result.getOrDefault(destinations.get(0), new SaleChangeQuantityTarget(0L, ZERO, ZERO));
            result.put(destinations.get(0), new SaleChangeQuantityTarget(0L,
                    old.firstQuantity().add(q(row.getNormalQuantity())), old.secondQuantity().add(q(row.getGiveawayQuantity()))));
        });
        return result;
    }

    /**
     * 按变更前已提交的供货计划校正普通待发的标品、赠品预填数量，不改总量和已出库分类。
     */
    private List<WmsInvoiceProductSku> normalizeCategories(List<WmsInvoiceProductSku> rows,
            SaleChangeQuantityTarget budget, SaleChangeQuantityTarget unplanned,
            Map<Long, WmsInvoiceProduct> parents, Map<Long, WmsInvoiceBase> heads,
            Map<String, SaleChangeShipmentFloor> floors) {
        BigDecimal normal = rows.stream().map(row -> q(row.getNormalQuantity())).reduce(ZERO, BigDecimal::add);
        BigDecimal giveaway = rows.stream().map(row -> q(row.getGiveawayQuantity())).reduce(ZERO, BigDecimal::add);
        BigDecimal normalBudget = budget.firstQuantity().subtract(unplanned.firstQuantity());
        BigDecimal giveawayBudget = budget.secondQuantity().subtract(unplanned.secondQuantity());
        BigDecimal toGiveaway = normal.subtract(normalBudget).max(ZERO).min(giveawayBudget.subtract(giveaway).max(ZERO));
        BigDecimal toNormal = giveaway.subtract(giveawayBudget).max(ZERO).min(normalBudget.subtract(normal).max(ZERO));
        List<WmsInvoiceProductSku> result = new ArrayList<>();
        for (WmsInvoiceProductSku old : rows.stream().sorted(Comparator
                .comparing((WmsInvoiceProductSku row) -> parents.get(row.getInvoiceProductSkuId()).getSourceInvoiceId())
                .thenComparing(WmsInvoiceProductSku::getInvoiceProductSkuId).reversed()).toList()) {
            if (Objects.equals(heads.get(parents.get(old.getInvoiceProductSkuId()).getSourceInvoiceId()).getBillStatus(),
                    BizOrderStatusEnum.COMPLETED.getValue())) {
                result.add(old);
                continue;
            }
            SaleChangeShipmentFloor floor = floors.get(shipmentKey(parents.get(old.getInvoiceProductSkuId()), old));
            BigDecimal gift = toGiveaway.min(q(old.getNormalQuantity()).subtract(floor.normal()).max(ZERO));
            BigDecimal standard = toNormal.min(q(old.getGiveawayQuantity()).subtract(floor.giveaway()).max(ZERO));
            WmsInvoiceProductSku row = new WmsInvoiceProductSku();
            BeanUtils.copyProperties(old, row);
            row.setNormalQuantity(q(old.getNormalQuantity()).subtract(gift).add(standard));
            row.setGiveawayQuantity(q(old.getGiveawayQuantity()).subtract(standard).add(gift));
            result.add(row);
            toGiveaway = toGiveaway.subtract(gift);
            toNormal = toNormal.subtract(standard);
        }
        return result;
    }

    /**
     * 按出运批次从晚到早减少本批数量，每行至少保留直发及未被取消或冲销的已执行数量。
     */
    private List<WmsInvoiceProductSku> reduce(List<WmsInvoiceProductSku> rows, SaleChangeQuantityTarget budget,
                                             SaleChangeQuantityTarget unplanned, Map<Long, WmsInvoiceProduct> parents,
                                             Map<Long, WmsInvoiceBase> heads, Map<String, SaleChangeShipmentFloor> floors) {
        List<WmsInvoiceProductSku> ordered = rows.stream().sorted(Comparator
                .comparing((WmsInvoiceProductSku row) -> parents.get(row.getInvoiceProductSkuId()).getSourceInvoiceId())
                .thenComparing(WmsInvoiceProductSku::getInvoiceProductSkuId).reversed()).toList();
        SaleChangeQuantityTarget scheduled = new SaleChangeQuantityTarget(0L,
                budget.firstQuantity().subtract(unplanned.firstQuantity()),
                budget.secondQuantity().subtract(unplanned.secondQuantity()));
        Map<Long, SaleChangeQuantityTarget> cuts = shipmentCuts(ordered, scheduled, parents, heads, floors);
        List<WmsInvoiceProductSku> result = new ArrayList<>();
        for (WmsInvoiceProductSku old : ordered) {
            SaleChangeQuantityTarget cut = cuts.get(old.getInvoiceProductSkuId());
            if (cut == null) {
                continue;
            }
            BigDecimal n = cut.firstQuantity();
            BigDecimal g = cut.secondQuantity();
            WmsInvoiceProductSku row = new WmsInvoiceProductSku();
            row.setInvoiceProductSkuId(old.getInvoiceProductSkuId());
            row.setInvoiceProductId(old.getInvoiceProductId());
            row.setSkuSnapshotId(old.getSkuSnapshotId());
            row.setStockUp(old.getStockUp());
            row.setSkuNormalQuantity(budget.firstQuantity());
            row.setSkuGiveawayQuantity(budget.secondQuantity());
            row.setNormalQuantity(q(old.getNormalQuantity()).subtract(n));
            row.setGiveawayQuantity(q(old.getGiveawayQuantity()).subtract(g));
            row.setSkuPlannedShipmentCount(q(old.getSkuPlannedShipmentCount()).subtract(n).subtract(g));
            row.setNonDirectDeliveryNum(q(old.getNonDirectDeliveryNum()).subtract(n).subtract(g));
            row.setSkuFreezeNonDirectDeliveryNum(q(old.getSkuFreezeNonDirectDeliveryNum()).subtract(n).subtract(g).max(ZERO));
            row.setSkuFreezeCount(q(old.getSkuFreezeCount()).subtract(n).subtract(g).max(ZERO));
            result.add(row);
        }
        return result;
    }

    /**
     * 保留标品、赠品最低数量和未取消的分配数量，并将撤配减量限制在原出运行，不转移到其他出运计划单。
     */
    private Map<Long, SaleChangeQuantityTarget> shipmentCuts(List<WmsInvoiceProductSku> ordered,
            SaleChangeQuantityTarget budget, Map<Long, WmsInvoiceProduct> parents,
            Map<Long, WmsInvoiceBase> heads, Map<String, SaleChangeShipmentFloor> floors) {
        List<WmsInvoiceProductSku> mutable = ordered.stream().filter(row -> !Objects.equals(
                heads.get(parents.get(row.getInvoiceProductSkuId()).getSourceInvoiceId()).getBillStatus(),
                BizOrderStatusEnum.COMPLETED.getValue())).toList();
        BigDecimal minimumNormal = ZERO;
        BigDecimal minimumGiveaway = ZERO;
        BigDecimal maximumNormal = ZERO;
        BigDecimal maximumGiveaway = ZERO;
        BigDecimal minimumTotal = ZERO;
        BigDecimal maximumTotal = ZERO;
        for (WmsInvoiceProductSku row : mutable) {
            SaleChangeShipmentFloor floor = floors.get(shipmentKey(parents.get(row.getInvoiceProductSkuId()), row));
            BigDecimal total = reductionCapacity(row, floor);
            BigDecimal n = q(row.getNormalQuantity()).subtract(floor.normal()).min(total);
            BigDecimal g = q(row.getGiveawayQuantity()).subtract(floor.giveaway()).min(total);
            if (floor.cancelled().compareTo(total) > 0) {
                throw inconsistent(row.getInvoiceProductSkuId(), "原撤配量超过普通出运可减量");
            }
            minimumNormal = minimumNormal.add(floor.cancelled().subtract(g).max(ZERO));
            minimumGiveaway = minimumGiveaway.add(floor.cancelled().subtract(n).max(ZERO));
            maximumNormal = maximumNormal.add(n);
            maximumGiveaway = maximumGiveaway.add(g);
            minimumTotal = minimumTotal.add(floor.cancelled());
            maximumTotal = maximumTotal.add(total);
        }
        BigDecimal normal = ordered.stream().map(row -> q(row.getNormalQuantity())).reduce(ZERO, BigDecimal::add)
                .subtract(budget.firstQuantity()).max(ZERO);
        BigDecimal giveaway = ordered.stream().map(row -> q(row.getGiveawayQuantity())).reduce(ZERO, BigDecimal::add)
                .subtract(budget.secondQuantity()).max(ZERO);
        // 指定分配明细的取消量可能超过本批超出可发上限的数量；只补足取消该分配所必需的最小减量。
        BigDecimal requiredNormal = normal.max(minimumNormal);
        BigDecimal requiredGiveaway = giveaway.max(minimumGiveaway);
        BigDecimal total = requiredNormal.add(requiredGiveaway).max(minimumTotal);
        normal = maximumNormal.min(total.subtract(requiredGiveaway));
        giveaway = total.subtract(normal);
        if (total.compareTo(maximumTotal) > 0 || normal.compareTo(requiredNormal) < 0
                || giveaway.compareTo(maximumGiveaway) > 0) {
            throw inconsistent(ordered.get(0).getInvoiceProductSkuId(), "出运类别或原撤配量不能覆盖目标减量");
        }
        Map<Long, SaleChangeQuantityTarget> result = new HashMap<>();
        for (WmsInvoiceProductSku row : mutable) {
            SaleChangeShipmentFloor floor = floors.get(shipmentKey(parents.get(row.getInvoiceProductSkuId()), row));
            BigDecimal capacity = reductionCapacity(row, floor);
            BigDecimal normalCapacity = q(row.getNormalQuantity()).subtract(floor.normal()).min(capacity);
            BigDecimal giveawayCapacity = q(row.getGiveawayQuantity()).subtract(floor.giveaway()).min(capacity);
            BigDecimal minN = floor.cancelled().subtract(giveawayCapacity).max(ZERO);
            BigDecimal minG = floor.cancelled().subtract(normalCapacity).max(ZERO);
            minimumNormal = minimumNormal.subtract(minN);
            minimumGiveaway = minimumGiveaway.subtract(minG);
            maximumNormal = maximumNormal.subtract(normalCapacity);
            maximumGiveaway = maximumGiveaway.subtract(giveawayCapacity);
            minimumTotal = minimumTotal.subtract(floor.cancelled());
            maximumTotal = maximumTotal.subtract(capacity);
            // 先为后续产品行留足标品、赠品及撤配数量，再按出运批次从晚到早计算本行可减数量。
            BigDecimal lowerN = minN.max(normal.subtract(maximumNormal));
            BigDecimal lowerG = minG.max(giveaway.subtract(maximumGiveaway));
            BigDecimal upperN = normalCapacity.min(normal.subtract(minimumNormal));
            BigDecimal upperG = giveawayCapacity.min(giveaway.subtract(minimumGiveaway));
            BigDecimal amount = capacity.min(normal.add(giveaway).subtract(minimumTotal)).min(upperN.add(upperG));
            BigDecimal n = upperN.min(amount.subtract(lowerG));
            BigDecimal g = amount.subtract(n);
            if (amount.compareTo(floor.cancelled().max(normal.add(giveaway).subtract(maximumTotal))) < 0
                    || n.compareTo(lowerN) < 0 || g.compareTo(upperG) > 0) {
                throw inconsistent(row.getInvoiceProductSkuId(), "逐行撤配与剩余类别预算不符");
            }
            result.put(row.getInvoiceProductSkuId(), new SaleChangeQuantityTarget(0L, n, g));
            normal = normal.subtract(n);
            giveaway = giveaway.subtract(g);
        }
        if (normal.signum() != 0 || giveaway.signum() != 0) {
            throw inconsistent(ordered.get(0).getInvoiceProductSkuId(), "出运本批类别或普通待发余量不足");
        }
        return result;
    }

    /**
     * 根据原出运产品行、SKU和备货方式匹配分配及出库数据。
     */
    private String shipmentKey(WmsInvoiceProduct parent, WmsInvoiceProductSku sku) {
        return parent.getInvoiceProductId() + ":" + sku.getSkuPdId() + ":" + sku.getStockUp();
    }

    /**
     * 可减数量同时受普通待发数量、标品赠品最低保留量及有效分配数量限制。
     */
    private BigDecimal reductionCapacity(WmsInvoiceProductSku row, SaleChangeShipmentFloor floor) {
        return q(row.getNormalQuantity()).add(q(row.getGiveawayQuantity())).subtract(floor.total()).max(ZERO)
                .min(q(row.getNonDirectDeliveryNum()));
    }

    /**
     * 按产品快照和备货方式汇总同一产品的出运可发数量。
     */
    private String key(Long spu, Long sku, Integer stockUp) {
        return spu + ":" + sku + ":" + stockUp;
    }

    /**
     * 历史空数量按零读取。
     */
    private BigDecimal q(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    /**
     * 来源不匹配或可发数量不足时停止计算，整份方案不执行。
     */

    private ServiceException inconsistent(Object id, String reason) {
        ServiceException exception = new ServiceException(CommonErrorCode.OPERATION_ERROR);
        exception.initCause(new IllegalStateException("销售变更处理异常，id=" + id + "，reason=" + reason));
        return exception;
    }
}
