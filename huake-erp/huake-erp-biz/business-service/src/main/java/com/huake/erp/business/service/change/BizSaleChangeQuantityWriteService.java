package com.huake.erp.business.service.change;

import com.huake.erp.business.dao.BizSaleChangeQuantityMapper;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.internal.model.SaleChangeEntryLine;
import com.huake.erp.business.internal.model.SaleChangeQuantityDemand;
import com.huake.erp.business.internal.model.SaleChangeQuantityExecution;
import com.huake.erp.business.internal.model.SaleChangeQuantityGroup;
import com.huake.erp.business.internal.model.SaleChangeQuantitySource;
import com.huake.erp.business.internal.model.SaleChangeQuantityTarget;
import com.huake.erp.business.internal.model.SaleChangeQuantityWrites;
import com.huake.erp.business.internal.model.SaleChangeSupplyLine;
import com.huake.erp.business.internal.model.SaleChangeShipmentPlan;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 在最后一次本地事务中，按审批时保存的结果更新供货计划、供本销售使用的数量及未完成入库单的待入库数量。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class BizSaleChangeQuantityWriteService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    @Resource
    private BizSaleChangeQuantityMapper quantityMapper;
    @Resource
    private BizSaleChangeShipmentService shipmentService;

    /**
     * 调用方须已取得销售订单锁并开启事务；不修改已完成工厂发货单和已完成入库单。
     *
     * @param execution 审批时保存的完整执行方案
     */
    public void apply(SaleChangeQuantityExecution execution) {
        // 1. 直接使用审批时保存的最终数量，失败重试时不按当前可用数量重新计算。
        SaleChangeQuantityWrites writes = execution.writes();
        clearLegacyFactoryDrafts(execution);
        List<BizSupplyPlanProductSku> skus = writes.planSkus();
        List<BizSupplyPlanProduct> products = writes.planProducts();
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        if (!skus.isEmpty()) {
            requireRows(quantityMapper.updatePlanSkus(skus, orgId), skus.size());
        }
        if (!products.isEmpty()) {
            requireRows(quantityMapper.updatePlanProducts(products, orgId), products.size());
        }
        // 2. 采购、生产和委外分别批量更新供本销售使用的saleNum，不改合同数量及实际入库、出库数量。
        List<SaleChangeQuantityTarget> purchases = writes.purchases();
        List<SaleChangeQuantityTarget> production = writes.production();
        List<SaleChangeQuantityTarget> outsourcing = writes.outsourcing();
        if (!purchases.isEmpty()) {
            requireRows(quantityMapper.updatePurchaseShares(purchases, orgId), purchases.size());
        }
        if (!production.isEmpty()) {
            requireRows(quantityMapper.updateProductionShares(production, orgId), production.size());
        }
        if (!outsourcing.isEmpty()) {
            requireRows(quantityMapper.updateOutsourcingShares(outsourcing, orgId), outsourcing.size());
        }
        // 3. 同一采购的多张欠入库草稿共用本销售剩余待入库数量，不改采购合同尚欠的实物入库数量。
        Map<Integer, List<SaleChangeQuantityTarget>> entries = writes.entryBudgets();
        List<SaleChangeQuantityTarget> purchaseEntries = entries.getOrDefault(BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), List.of());
        List<SaleChangeQuantityTarget> productionEntries = entries.getOrDefault(
                BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(), List.of());
        List<SaleChangeQuantityTarget> outsourcingEntries = entries.getOrDefault(
                BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue(), List.of());
        if (!purchaseEntries.isEmpty()) {
            requireRows(quantityMapper.updatePurchaseEntryBudgets(purchaseEntries, orgId), purchaseEntries.size());
        }
        if (!productionEntries.isEmpty()) {
            requireRows(quantityMapper.updateProductionEntryBudgets(productionEntries, orgId), productionEntries.size());
        }
        if (!outsourcingEntries.isEmpty()) {
            requireRows(quantityMapper.updateOutsourcingEntryBudgets(outsourcingEntries, orgId), outsourcingEntries.size());
        }
        log.info("销售变更后的供货计划及来源数量已写入，saleId={}，skuCount={}，sourceCount={}",
                execution.sale().getReservationBillId(), skus.size(), execution.plan().sources().size());
    }

    /**
     * 审批登记任务前计算好所有ERP单据需更新的最终数量；本方法只计算，不写数据。
     *
     * @param execution 已核对的变更前数量及执行方案
     * @return 可保存到任务步骤中的ERP单据最终数量
     */
    public SaleChangeQuantityWrites freeze(SaleChangeQuantityExecution execution) {
        log.debug("开始计算各张ERP单据变更后的数量，saleId={}", execution.sale().getReservationBillId());
        // 1. 按已核对的供货计划及来源数量，计算出运计划单和未完成入库单变更后的数量。
        Map<Long, SaleChangeQuantityTarget> targets = execution.plan().sources().stream()
                .collect(Collectors.toMap(SaleChangeQuantityTarget::id, Function.identity()));
        Map<Long, SaleChangeQuantityTarget> groups = execution.plan().groups().stream()
                .collect(Collectors.toMap(SaleChangeQuantityTarget::id, Function.identity()));
        List<BizSupplyPlanProductSku> skus = planSkus(execution, groups, targets);
        SaleChangeShipmentPlan shipment = shipmentService.freeze(execution, skus);
        Map<Integer, List<SaleChangeQuantityTarget>> entries = entryTargets(execution, targets);
        // 2. 收集需要取消的审批，与待更新数量一起保存到任务中。
        Map<Integer, List<Long>> approvals = new HashMap<>(shipment.approvals());
        Map<Integer, Set<Long>> entryIds = new HashMap<>();
        entries.forEach((type, rows) -> entryIds.put(type, rows.stream().map(SaleChangeQuantityTarget::id).collect(Collectors.toSet())));
        execution.facts().supply().entries().stream()
                .filter(row -> Objects.equals(row.billStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                        && entryIds.getOrDefault(row.entryType(), Set.of()).contains(row.productId()))
                .forEach(row -> approvals.computeIfAbsent(row.entryType(), ignored -> new ArrayList<>()).add(row.entryId()));
        approvals.replaceAll((type, ids) -> ids.stream().distinct().sorted().toList());
        shipment = new SaleChangeShipmentPlan(shipment.invoices(), shipment.products(), shipment.skuTargets(),
                shipment.packingProducts(), shipment.packingSkus(), shipment.outboundProducts(), shipment.outboundSkus(),
                approvals, shipment.invoiceRebuilds(), shipment.packingCancellations(), shipment.inspectionSkus());
        return new SaleChangeQuantityWrites(skus, planProducts(execution, skus), sourceTargets(execution, targets, 1),
                sourceTargets(execution, targets, 2), sourceTargets(execution, targets, 5), entries, shipment);
    }

    private List<SaleChangeQuantityTarget> sourceTargets(SaleChangeQuantityExecution execution,
                                                        Map<Long, SaleChangeQuantityTarget> targets, int stockUp) {
        return execution.facts().supply().supplies().stream()
                .filter(source -> source.stockUpType() == stockUp && targets.containsKey(source.productId()))
                .map(source -> targets.get(source.productId())).toList();
    }

    private List<BizSupplyPlanProductSku> planSkus(SaleChangeQuantityExecution execution,
                                                  Map<Long, SaleChangeQuantityTarget> groups,
                                                  Map<Long, SaleChangeQuantityTarget> sources) {
        Map<Long, SaleChangeQuantityGroup> facts = execution.facts().groups().stream()
                .collect(Collectors.toMap(SaleChangeQuantityGroup::productSkuId, Function.identity()));
        Map<Long, Long> parents = new HashMap<>();
        execution.facts().supply().products().forEach(product -> product.getSkuList().forEach(sku ->
                parents.put(sku.getProductSkuId(), product.getProductId())));
        List<BizSupplyPlanProductSku> result = new ArrayList<>();
        groups.forEach((id, target) -> {
            SaleChangeQuantityGroup group = facts.get(id);
            BizSupplyPlanProductSku row = new BizSupplyPlanProductSku();
            row.setProductSkuId(id);
            row.setProductId(parents.get(id));
            row.setSkuNormalQuantity(target.firstQuantity());
            row.setSkuGiveawayQuantity(target.secondQuantity());
            BigDecimal retained = ZERO;
            for (SaleChangeQuantitySource source : group.sources()) {
                retained = retained.add(sources.containsKey(source.productId())
                        ? sources.get(source.productId()).secondQuantity() : source.retainedQuantity());
            }
            row.setReceiptQuantity(retained);
            result.add(row);
        });
        // 多张草稿共用本销售的未提交需求；草稿重复保存了整单数量时，也不能重复分配可供数量。
        Map<Long, SaleChangeQuantityTarget> unsubmitted = execution.plan().unsubmitted().stream()
                .collect(Collectors.toMap(SaleChangeQuantityTarget::id, Function.identity()));
        Map<Long, Long> saleBySnapshot = execution.saleLinesBySnapshot();
        Map<Long, BizSupplyPlanBase> plans = execution.facts().supply().plans().stream()
                .collect(Collectors.toMap(BizSupplyPlanBase::getId, Function.identity()));
        List<BizSupplyPlanProduct> drafts = execution.facts().supply().products().stream()
                .filter(product -> Objects.equals(plans.get(product.getSupplyPlanId()).getStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue()))
                .sorted(Comparator.comparing(BizSupplyPlanProduct::getSupplyPlanId).thenComparing(BizSupplyPlanProduct::getProductId)).toList();
        Map<Long, BigDecimal> usedNormal = new HashMap<>();
        Map<Long, BigDecimal> usedGiveaway = new HashMap<>();
        for (BizSupplyPlanProduct product : drafts) {
            Long saleLine = saleBySnapshot.get(product.getSpuSnapshotId());
            SaleChangeQuantityTarget remaining = unsubmitted.get(saleLine);
            if (remaining == null) {
                throw inconsistent(product.getProductId(), "草稿原销售行无法证明");
            }
            for (BizSupplyPlanProductSku sku : product.getSkuList().stream()
                    .sorted(Comparator.comparing(BizSupplyPlanProductSku::getProductSkuId)).toList()) {
                BigDecimal normal = quantity(sku.getSkuNormalQuantity()).min(
                        remaining.firstQuantity().subtract(usedNormal.getOrDefault(saleLine, ZERO)));
                BigDecimal giveaway = quantity(sku.getSkuGiveawayQuantity()).min(
                        remaining.secondQuantity().subtract(usedGiveaway.getOrDefault(saleLine, ZERO)));
                usedNormal.merge(saleLine, normal, BigDecimal::add);
                usedGiveaway.merge(saleLine, giveaway, BigDecimal::add);
                BizSupplyPlanProductSku row = new BizSupplyPlanProductSku();
                row.setProductSkuId(sku.getProductSkuId());
                row.setProductId(product.getProductId());
                row.setSkuNormalQuantity(normal);
                row.setSkuGiveawayQuantity(giveaway);
                row.setReceiptQuantity(Objects.equals(sku.getStockUp(), 0) ? normal.add(giveaway) : ZERO);
                result.add(row);
            }
        }
        return result;
    }

    private List<BizSupplyPlanProduct> planProducts(SaleChangeQuantityExecution execution, List<BizSupplyPlanProductSku> targets) {
        Map<Long, SaleChangeQuantityDemand> bySnapshot = new HashMap<>();
        Map<Long, SaleChangeQuantityDemand> demands = execution.demands().stream()
                .collect(Collectors.toMap(SaleChangeQuantityDemand::productId, Function.identity()));
        execution.saleLinesBySnapshot().forEach((snapshot, id) -> bySnapshot.put(snapshot, demands.get(id)));
        Map<Long, BizSupplyPlanBase> plans = execution.facts().supply().plans().stream()
                .collect(Collectors.toMap(BizSupplyPlanBase::getId, Function.identity()));
        List<BizSupplyPlanProduct> ordered = execution.facts().supply().products().stream().sorted(Comparator
                .comparing((BizSupplyPlanProduct product) -> plans.get(product.getSupplyPlanId()).getSubmitDate(),
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(BizSupplyPlanProduct::getSupplyPlanId).thenComparing(BizSupplyPlanProduct::getProductId)).toList();
        Map<Long, List<BizSupplyPlanProductSku>> byProduct = targets.stream()
                .collect(Collectors.groupingBy(BizSupplyPlanProductSku::getProductId));
        Map<Long, BigDecimal> previousNormal = new HashMap<>();
        Map<Long, BigDecimal> previousGiveaway = new HashMap<>();
        List<BizSupplyPlanProduct> result = new ArrayList<>();
        for (BizSupplyPlanProduct product : ordered) {
            SaleChangeQuantityDemand demand = bySnapshot.get(product.getSpuSnapshotId());
            if (demand == null) {
                throw inconsistent(product.getProductId(), "销售原行未核平");
            }
            List<BizSupplyPlanProductSku> skus = byProduct.getOrDefault(product.getProductId(), List.of());
            BizSupplyPlanProduct row = new BizSupplyPlanProduct();
            row.setProductId(product.getProductId());
            row.setNormalQuantity(demand.targetNormalQuantity());
            row.setGiveawayQuantity(demand.targetGiveawayQuantity());
            row.setSentNormalQuantity(previousNormal.getOrDefault(demand.productId(), ZERO));
            row.setSentGiveawayQuantity(previousGiveaway.getOrDefault(demand.productId(), ZERO));
            row.setReceiptQuantity(skus.stream().map(BizSupplyPlanProductSku::getReceiptQuantity).reduce(ZERO, BigDecimal::add));
            row.setUnitPrice(product.getUnitPrice());
            result.add(row);
            if (Set.of(BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue())
                    .contains(plans.get(product.getSupplyPlanId()).getStatus())) {
                previousNormal.merge(demand.productId(), skus.stream().map(BizSupplyPlanProductSku::getSkuNormalQuantity)
                        .reduce(ZERO, BigDecimal::add), BigDecimal::add);
                previousGiveaway.merge(demand.productId(), skus.stream().map(BizSupplyPlanProductSku::getSkuGiveawayQuantity)
                        .reduce(ZERO, BigDecimal::add), BigDecimal::add);
            }
        }
        return result;
    }

    private Map<Integer, List<SaleChangeQuantityTarget>> entryTargets(SaleChangeQuantityExecution execution,
                                                                    Map<Long, SaleChangeQuantityTarget> targets) {
        Map<Integer, List<SaleChangeQuantityTarget>> result = new LinkedHashMap<>();
        Map<String, List<SaleChangeEntryLine>> bySource = execution.facts().supply().entries().stream()
                .filter(line -> Set.of(BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue())
                        .contains(line.billStatus()))
                .sorted(Comparator.comparing(SaleChangeEntryLine::createTime, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(SaleChangeEntryLine::productId))
                .collect(Collectors.groupingBy(line -> line.sourceOrderType() + ":" + line.sourceOrderId()
                        + ":" + line.spuSnapshotId() + ":" + line.skuSnapshotId()));
        for (SaleChangeSupplyLine source : execution.facts().supply().supplies()) {
            SaleChangeQuantityTarget target = targets.get(source.productId());
            if (target == null) {
                continue;
            }
            BigDecimal budget = target.firstQuantity().subtract(target.secondQuantity());
            List<SaleChangeEntryLine> entries = bySource.getOrDefault(source.orderType() + ":" + source.orderId()
                    + ":" + source.spuSnapshotId() + ":" + source.skuSnapshotId(), List.of());
            for (SaleChangeEntryLine entry : entries) {
                BigDecimal amount = budget.min(quantity(entry.unreceivedQuantity()));
                budget = budget.subtract(amount);
                if (amount.compareTo(quantity(entry.needFreezeQuantity())) != 0) {
                    result.computeIfAbsent(entry.entryType(), ignored -> new ArrayList<>())
                            .add(new SaleChangeQuantityTarget(entry.productId(), amount, ZERO));
                }
            }
        }
        return result;
    }

    /**
     * 只清除从同一采购已完成批次继承的工厂绑定，且必须能核对到该历史批次；不解除新工厂发货单已建立的绑定。
     */
    private void clearLegacyFactoryDrafts(SaleChangeQuantityExecution execution) {
        Map<Long, Long> completed = execution.facts().supply().factories().stream()
                .filter(row -> Objects.equals(row.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .collect(Collectors.toMap(row -> row.getNoticeId(), row -> row.getSourceOrderId()));
        Map<Long, SaleChangeEntryLine> parents = execution.facts().supply().entries().stream()
                .filter(row -> Objects.equals(row.entryType(), BizSourceBillTypeEnum.ENTRY_SHEET.getValue()))
                .collect(Collectors.toMap(SaleChangeEntryLine::productId, Function.identity()));
        Set<Long> changed = execution.plan().sources().stream().map(SaleChangeQuantityTarget::id).collect(Collectors.toSet());
        Set<Long> purchases = execution.facts().supply().supplies().stream()
                .filter(row -> row.stockUpType() == 1 && changed.contains(row.productId()))
                .map(SaleChangeSupplyLine::orderId).collect(Collectors.toSet());
        Set<Long> ids = new TreeSet<>();
        for (SaleChangeEntryLine entry : execution.facts().supply().entries()) {
            if (!Objects.equals(entry.entryType(), BizSourceBillTypeEnum.ENTRY_SHEET.getValue())
                    || Objects.equals(entry.billStatus(), BizOrderStatusEnum.COMPLETED.getValue())
                    || !purchases.contains(entry.sourceOrderId()) || !completed.containsKey(entry.noticeId())) {
                continue;
            }
            SaleChangeEntryLine parent = parents.get(entry.parentProductId());
            if (parent == null || !Objects.equals(parent.sourceOrderId(), entry.sourceOrderId())
                    || !Objects.equals(parent.spuSnapshotId(), entry.spuSnapshotId())
                    || !Objects.equals(parent.skuSnapshotId(), entry.skuSnapshotId())
                    || !Objects.equals(completed.get(entry.noticeId()), entry.sourceOrderId())
                    || !Objects.equals(parent.billStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                throw inconsistent(entry.entryId(), "历史欠入的完成父批次不能证明");
            }
            ids.add(entry.entryId());
        }
        if (!ids.isEmpty()) {
            List<Long> entries = new ArrayList<>(ids);
            Long orgId = SecurityUtil.getSimpleUser().getOrgId();
            quantityMapper.clearLegacyEntryPositions(entries, orgId);
            quantityMapper.clearLegacyEntryProducts(entries, orgId);
            requireRows(quantityMapper.clearLegacyEntryHeads(entries, orgId), entries.size());
        }
    }

    private BigDecimal quantity(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private void requireRows(int actual, int expected) {
        if (actual != expected) {
            throw inconsistent(expected, "本地目标写入行数不符，actual=" + actual + "，expected=" + expected);
        }
    }

    private ServiceException inconsistent(Object id, String reason) {
        ServiceException exception = new ServiceException(CommonErrorCode.OPERATION_ERROR);
        exception.initCause(new IllegalStateException("销售变更处理异常，id=" + id + "，reason=" + reason));
        return exception;
    }
}
