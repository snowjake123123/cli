package com.huake.erp.business.service.change;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.internal.model.SaleChangeQuantityTarget;
import com.huake.erp.business.internal.model.SaleChangeShipmentPlan;
import com.huake.erp.business.internal.model.SaleChangeQuantityExecution;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProduct;
import com.huake.erp.wms.service.WmsOutQualityInspectionProductService;
import com.huake.erp.wms.service.WmsDeclarationDocumentsService;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.service.WmsInvoiceProductService;
import java.util.HashSet;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProductSku;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.entity.WmsPackingProductSkuInfo;
import com.huake.erp.wms.service.WmsOutboundDeliveryBaseService;
import com.huake.erp.wms.service.WmsOutboundDeliveryProductService;
import com.huake.erp.wms.service.WmsOutboundDeliveryProductSkuService;
import com.huake.erp.wms.service.WmsPackingBaseService;
import com.huake.erp.wms.service.WmsPackingProductService;
import com.huake.erp.wms.service.WmsPackingProductSkuService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 计算销售减量后的拣配和出库数量；普通出运可删除重建，直发及已出库单据保留。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class BizSaleChangeShipmentChildService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    @Resource
    private BizSaleChangePackingQuantityService packingQuantityService;
    @Resource
    private BizSaleChangeEmptyPackingService emptyPackingService;
    @Resource
    private WmsInvoiceProductService invoiceProductService;
    @Resource
    private WmsPackingBaseService packingService;
    @Resource
    private WmsDeclarationDocumentsService declarationService;
    @Resource
    private WmsOutQualityInspectionProductService inspectionProductService;
    @Resource
    private WmsPackingProductService packingProductService;
    @Resource
    private WmsPackingProductSkuService packingSkuService;
    @Resource
    private WmsOutboundDeliveryBaseService outboundService;
    @Resource
    private WmsOutboundDeliveryProductService outboundProductService;
    @Resource
    private WmsOutboundDeliveryProductSkuService outboundSkuService;

    /**
     * 批量读取出运计划单关联的拣配和出库单，将可发数量分配给各明细，同一份数量只分配一次。
     *
     * @param plan 已计算的出运数量方案
     * @param execution 已确定各供货来源及撤拣请求的执行方案
     * @return 包含拣配、出库数量及需取消审批单据的完整方案
     */
    public SaleChangeShipmentPlan freeze(SaleChangeShipmentPlan plan, SaleChangeQuantityExecution execution) {
        log.debug("开始计算销售关联拣配单和出库单变更后的数量，saleId={}", execution.sale().getReservationBillId());
        // 1. 已完成出运的标品、赠品数量已与WMS总出库量核对，不再用下游单据的预填分类重算。
        List<Long> invoiceIds = plan.invoices().stream().filter(row -> !completed(row.getBillStatus()))
                .map(row -> row.getInvoiceId()).toList();
        if (invoiceIds.isEmpty()) {
            log.info("出运计划单均已完成，保留原拣配单和出库单数量，saleId={}", execution.sale().getReservationBillId());
            return plan;
        }
        List<WmsPackingBase> packings = packingService.list(new LambdaQueryWrapper<WmsPackingBase>()
                .in(WmsPackingBase::getSourceOrderId, invoiceIds)
                .ne(WmsPackingBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        Map<Long, WmsPackingBase> heads = packings.stream()
                .collect(Collectors.toMap(WmsPackingBase::getPackingId, Function.identity()));
        List<WmsPackingProduct> products = heads.isEmpty() ? List.of() : packingProductService.list(
                new LambdaQueryWrapper<WmsPackingProduct>().in(WmsPackingProduct::getPackingId, heads.keySet())
                        .in(WmsPackingProduct::getSpuSnapshotId, execution.saleLinesBySnapshot().keySet()));
        List<WmsPackingProductSkuInfo> skus = products.isEmpty() ? List.of() : packingSkuService.getSukInfosByPackingProductIds(
                products.stream().map(WmsPackingProduct::getPackingProductId).toList());
        List<WmsOutboundDeliveryBase> outbounds = outboundService.list(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                .and(query -> query.eq(WmsOutboundDeliveryBase::getSourceBillType, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())
                        .in(WmsOutboundDeliveryBase::getSourceBillId, invoiceIds)
                        .or(!heads.isEmpty(), child -> child
                                .eq(WmsOutboundDeliveryBase::getSourceBillType, BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                                .in(WmsOutboundDeliveryBase::getSourceBillId, heads.keySet())))
                .ne(WmsOutboundDeliveryBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        Map<Long, WmsOutboundDeliveryBase> outboundHeads = outbounds.stream()
                .collect(Collectors.toMap(WmsOutboundDeliveryBase::getBillId, Function.identity()));
        Set<Long> shipmentSnapshots = plan.products().stream().map(WmsInvoiceProduct::getSpuSnapshotId).collect(Collectors.toSet());
        Map<Long, WmsOutboundDeliveryProduct> outboundProducts = outboundProducts(outboundHeads.keySet(), shipmentSnapshots);
        List<WmsOutboundDeliveryProductSku> outboundSkus = outboundProducts.isEmpty() ? List.of()
                : outboundSkuService.selectSkuByProductIds(new ArrayList<>(outboundProducts.keySet()));
        Map<String, SaleChangeQuantityTarget> fixedOutbound = fixedInvoiceOutbound(outboundSkus, outboundProducts, outboundHeads, heads);
        Map<String, SaleChangeQuantityTarget> invoiceBudgets = invoiceBudgets(plan, fixedOutbound, invoiceIds);
        Map<String, SaleChangeQuantityTarget> completedOutbound = completedPackingOutbound(outboundSkus, outboundProducts, outboundHeads);
        Map<Long, WmsPackingProduct> parents = products.stream()
                .collect(Collectors.toMap(WmsPackingProduct::getPackingProductId, Function.identity()));
        Map<String, BigDecimal> pickCancellations = new HashMap<>();
        execution.actions().picks().forEach(request -> request.getCancelItems().forEach(item -> {
            if (!Objects.equals(request.getExecutionBill().getExecutionBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())) {
                throw inconsistent(item.getOriginalPickingRecordId(), "原拣货不是拣配包装来源");
            }
            pickCancellations.merge(key(request.getExecutionBill().getExecutionBillId(),
                    item.getExecutionBillProduct().getExecutionBillPdId(), item.getSkuPdId()), item.getCancelQuantity(), BigDecimal::add);
        }));
        List<WmsPackingProductSkuInfo> targets = packingTargets(skus, parents, heads, new HashMap<>(invoiceBudgets),
                pickCancellations, completedOutbound);
        Map<Long, WmsPackingProductSkuInfo> targetIndex = targets.stream()
                .collect(Collectors.toMap(WmsPackingProductSkuInfo::getPackingProductSkuId, Function.identity()));
        Map<Long, List<WmsPackingProductSkuInfo>> byProduct = skus.stream()
                .map(old -> targetIndex.getOrDefault(old.getPackingProductSkuId(), old))
                .collect(Collectors.groupingBy(WmsPackingProductSkuInfo::getPackingProductId));
        List<WmsPackingProduct> productTargets = new ArrayList<>();
        targets.stream().map(WmsPackingProductSkuInfo::getPackingProductId).distinct()
                .forEach(id -> productTargets.add(packingProduct(parents.get(id), byProduct.get(id))));
        // 未变更的下游产品仍占用其原数量；计算后续单据可发数量时不能漏掉这些产品。
        Map<String, SaleChangeQuantityTarget> outboundBudgets = new HashMap<>();
        for (WmsPackingProductSkuInfo old : skus) {
            WmsPackingProductSkuInfo row = targetIndex.getOrDefault(old.getPackingProductSkuId(), old);
            WmsPackingProduct parent = parents.get(row.getPackingProductId());
            add(outboundBudgets, key(parent.getPackingId(), parent.getSpuSnapshotId(), row.getSkuSnapshotId()),
                    q(row.getNormalQuantity()), q(row.getGiveawayQuantity()));
        }
        // 2. 按各张单据原关联关系分配剩余可发数量，不修改已完成出库单。
        SaleChangeShipmentPlan result = new SaleChangeShipmentPlan(plan.invoices(), plan.products(), plan.skuTargets(),
                productTargets, targets, List.of(), List.of(), plan.approvals(), List.of(), List.of(), List.of());
        result = outboundTargets(result, outboundHeads, outboundProducts, outboundSkus, outboundBudgets, invoiceBudgets);
        result = freezeInvoiceRebuilds(result, execution, heads, outbounds);
        List<Long> packingCancellations = emptyPackingService.freeze(result, execution, heads, parents);
        result = new SaleChangeShipmentPlan(result.invoices(), result.products(), result.skuTargets(), result.packingProducts(),
                result.packingSkus(), result.outboundProducts(), result.outboundSkus(), result.approvals(),
                result.invoiceRebuilds(), packingCancellations, List.of());
        return new SaleChangeShipmentPlan(result.invoices(), result.products(), result.skuTargets(), result.packingProducts(),
                result.packingSkus(), result.outboundProducts(), result.outboundSkus(), result.approvals(),
                result.invoiceRebuilds(), packingCancellations, packingQuantityService.check(result, execution));
    }

    /**
     * 先保留已出库单据的标品和赠品数量；撤销已完成拣配中的待发拣货时，不能减少这些已出库数量。
     */
    private Map<String, SaleChangeQuantityTarget> completedPackingOutbound(List<WmsOutboundDeliveryProductSku> skus,
            Map<Long, WmsOutboundDeliveryProduct> products, Map<Long, WmsOutboundDeliveryBase> heads) {
        Map<String, SaleChangeQuantityTarget> result = new HashMap<>();
        skus.forEach(row -> {
            WmsOutboundDeliveryProduct parent = products.get(row.getOutboundDeliveryProductId());
            WmsOutboundDeliveryBase head = heads.get(parent.getBillId());
            if (completed(head.getBillStatus()) && Objects.equals(head.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())) {
                add(result, key(head.getSourceBillId(), parent.getSpuSnapshotId(), row.getSkuSnapshotId()),
                        q(row.getNormalQuantity()), q(row.getGiveawayQuantity()));
            }
        });
        return result;
    }

    private Map<Long, WmsOutboundDeliveryProduct> outboundProducts(Set<Long> billIds, Set<Long> affectedSnapshots) {
        if (billIds.isEmpty()) {
            return Map.of();
        }
        return outboundProductService.listByBillIds(new ArrayList<>(billIds)).stream()
                .filter(row -> affectedSnapshots.contains(row.getSpuSnapshotId()))
                .collect(Collectors.toMap(WmsOutboundDeliveryProduct::getOutboundDeliveryProductId, Function.identity()));
    }

    /**
     * 直发出库及已完成普通出库保留各自的标品、赠品类别。通过拣配转出的出库单也按其源出运归集一次。
     */
    private Map<String, SaleChangeQuantityTarget> fixedInvoiceOutbound(List<WmsOutboundDeliveryProductSku> skus,
            Map<Long, WmsOutboundDeliveryProduct> products, Map<Long, WmsOutboundDeliveryBase> heads, Map<Long, WmsPackingBase> packings) {
        Map<String, SaleChangeQuantityTarget> fixed = new HashMap<>();
        for (WmsOutboundDeliveryProductSku row : skus) {
            WmsOutboundDeliveryProduct parent = products.get(row.getOutboundDeliveryProductId());
            WmsOutboundDeliveryBase head = heads.get(parent.getBillId());
            boolean direct = Boolean.TRUE.equals(head.getIsFactoryDirect());
            if (direct || completed(head.getBillStatus())) {
                String source = key(invoiceId(head, packings), parent.getSpuSnapshotId(), row.getSkuSnapshotId());
                add(fixed, deliveryKey(source, direct), q(row.getNormalQuantity()), q(row.getGiveawayQuantity()));
            }
        }
        return fixed;
    }

    /**
     * 同一出运源SKU先合计多种备货方式，再按本批普通、直发数量切分标品与赠品额度。
     */
    private Map<String, SaleChangeQuantityTarget> invoiceBudgets(SaleChangeShipmentPlan plan,
            Map<String, SaleChangeQuantityTarget> fixed, List<Long> invoiceIds) {
        Map<Long, WmsInvoiceProductSku> targets = plan.skuTargets().stream()
                .collect(Collectors.toMap(WmsInvoiceProductSku::getInvoiceProductSkuId, Function.identity()));
        Map<String, SaleChangeQuantityTarget> totals = new HashMap<>();
        Map<String, BigDecimal> directAmounts = new HashMap<>();
        Set<Long> activeIds = new HashSet<>(invoiceIds);
        plan.products().stream().filter(parent -> activeIds.contains(parent.getSourceInvoiceId())).forEach(parent -> {
            for (WmsInvoiceProductSku old : parent.getSkuList()) {
                WmsInvoiceProductSku row = targets.getOrDefault(old.getInvoiceProductSkuId(), old);
                String source = key(parent.getSourceInvoiceId(), parent.getSpuSnapshotId(), row.getSkuSnapshotId());
                add(totals, source, q(row.getNormalQuantity()), q(row.getGiveawayQuantity()));
                // 直发量由上游保护，数量更新对象只包含变动的字段。
                directAmounts.merge(source, q(old.getDirectDeliveryNum()), BigDecimal::add);
            }
        });
        Map<String, SaleChangeQuantityTarget> result = new HashMap<>();
        SaleChangeQuantityTarget zero = new SaleChangeQuantityTarget(0L, ZERO, ZERO);
        totals.forEach((source, total) -> {
            String ordinaryKey = deliveryKey(source, false);
            String directKey = deliveryKey(source, true);
            SaleChangeQuantityTarget ordinary = splitOrdinaryBudget(source, total, directAmounts.get(source),
                    fixed.getOrDefault(ordinaryKey, zero), fixed.getOrDefault(directKey, zero));
            result.put(ordinaryKey, ordinary);
            result.put(directKey, new SaleChangeQuantityTarget(0L,
                    total.firstQuantity().subtract(ordinary.firstQuantity()),
                    total.secondQuantity().subtract(ordinary.secondQuantity())));
        });
        return result;
    }

    /**
     * 已执行份额优先保留，余量沿用出运审批的普通优先分配标品规则。
     */
    private SaleChangeQuantityTarget splitOrdinaryBudget(String source, SaleChangeQuantityTarget total, BigDecimal directQuantity,
            SaleChangeQuantityTarget ordinaryFloor, SaleChangeQuantityTarget directFloor) {
        BigDecimal ordinaryQuantity = total.firstQuantity().add(total.secondQuantity()).subtract(directQuantity);
        BigDecimal lower = ordinaryFloor.firstQuantity()
                .max(ordinaryQuantity.subtract(total.secondQuantity().subtract(directFloor.secondQuantity())));
        BigDecimal upper = ordinaryQuantity.subtract(ordinaryFloor.secondQuantity())
                .min(total.firstQuantity().subtract(directFloor.firstQuantity()));
        if (lower.compareTo(upper) > 0) {
            throw inconsistent(source, "出运直发与普通类别额度不足以保留原出库数量");
        }
        return new SaleChangeQuantityTarget(0L, upper, ordinaryQuantity.subtract(upper));
    }

    /**
     * 先为已完成拣配保留数量，再按产品行ID为未完成拣配分配剩余标品、赠品数量。
     */
    private List<WmsPackingProductSkuInfo> packingTargets(List<WmsPackingProductSkuInfo> skus,
                                                         Map<Long, WmsPackingProduct> parents,
                                                         Map<Long, WmsPackingBase> heads,
                                                         Map<String, SaleChangeQuantityTarget> remaining,
                                                         Map<String, BigDecimal> pickCancellations,
                                                         Map<String, SaleChangeQuantityTarget> completedOutbound) {
        List<WmsPackingProductSkuInfo> targets = new ArrayList<>();
        List<WmsPackingProductSkuInfo> ordered = skus.stream().sorted(Comparator
                .comparing((WmsPackingProductSkuInfo row) -> !completed(heads.get(parents.get(row.getPackingProductId()).getPackingId())
                        .getBillStatus())).thenComparing(WmsPackingProductSkuInfo::getPackingProductSkuId)).toList();
        for (WmsPackingProductSkuInfo old : ordered) {
            WmsPackingProduct parent = parents.get(old.getPackingProductId());
            WmsPackingBase head = heads.get(parent.getPackingId());
            boolean direct = Boolean.TRUE.equals(head.getIsFactoryDirect());
            String key = deliveryKey(key(head.getSourceOrderId(), parent.getSpuSnapshotId(), old.getSkuSnapshotId()), direct);
            SaleChangeQuantityTarget cap = remaining.get(key);
            if (cap == null) {
                throw inconsistent(old.getPackingProductSkuId(), "子单SKU不能关联原出运预算");
            }
            BigDecimal cancelled = pickCancellations.remove(key(head.getPackingId(), old.getPackingProductId(), old.getSkuPdId()));
            cancelled = q(cancelled);
            boolean fixed = direct || completed(head.getBillStatus());
            // 未完成单据按来源单据剩余标品、赠品数量重新分配，并保留总数量上限；不能分别按旧预填数量截断。
            BigDecimal total = q(old.getNormalQuantity()).add(q(old.getGiveawayQuantity()))
                    .min(cap.firstQuantity().add(cap.secondQuantity()));
            BigDecimal n = fixed ? q(old.getNormalQuantity()) : q(old.getNormalQuantity()).min(total)
                    .min(cap.firstQuantity()).max(total.subtract(cap.secondQuantity()));
            BigDecimal g = fixed ? q(old.getGiveawayQuantity()) : total.subtract(n);
            if (cancelled.signum() > 0) {
                if (!completed(head.getBillStatus()) || Boolean.TRUE.equals(head.getIsFactoryDirect())) {
                    throw inconsistent(old.getPackingProductSkuId(), "撤拣来源与本地拣配状态不一致");
                }
                // 已完成拣配只减少本次明确撤销的待发拣货数量，不撤销整张完成单，也不改已出库部分。
                SaleChangeQuantityTarget shipped = completedOutbound.getOrDefault(
                        key(head.getPackingId(), parent.getSpuSnapshotId(), old.getSkuSnapshotId()),
                        new SaleChangeQuantityTarget(0L, ZERO, ZERO));
                BigDecimal retained = n.add(g).subtract(cancelled);
                n = n.min(retained.subtract(shipped.secondQuantity())).min(cap.firstQuantity())
                        .max(shipped.firstQuantity()).max(retained.subtract(cap.secondQuantity()));
                g = retained.subtract(n);
                if (g.compareTo(shipped.secondQuantity()) < 0) {
                    throw inconsistent(old.getPackingProductSkuId(), "精确撤拣量与类别预算不符");
                }
            }
            consume(remaining, key, n, g);
            if (n.compareTo(q(old.getNormalQuantity())) == 0 && g.compareTo(q(old.getGiveawayQuantity())) == 0) {
                continue;
            }
            if (n.add(g).compareTo(q(old.getDirectDeliveryNum())) < 0) {
                throw inconsistent(old.getPackingProductSkuId(), "拣配缩减将触及直发份额");
            }
            WmsPackingProductSkuInfo row = new WmsPackingProductSkuInfo();
            row.setPackingProductSkuId(old.getPackingProductSkuId());
            row.setPackingProductId(old.getPackingProductId());
            row.setSkuSnapshotId(old.getSkuSnapshotId());
            row.setNormalQuantity(n);
            row.setGiveawayQuantity(g);
            row.setSendNum(n.add(g));
            row.setNonDirectDeliveryNum(n.add(g).subtract(q(old.getDirectDeliveryNum())));
            targets.add(row);
        }
        if (!pickCancellations.isEmpty()) {
            throw inconsistent(pickCancellations.keySet(), "原撤拣产品或SKU在本地缺失");
        }
        return targets;
    }

    /**
     * 只返回需要修改的字段；packingNum是已打包的产品件数，不是箱数。
     */
    private WmsPackingProduct packingProduct(WmsPackingProduct old, List<WmsPackingProductSkuInfo> rows) {
        BigDecimal send = rows.stream().map(row -> q(row.getNormalQuantity()).add(q(row.getGiveawayQuantity())))
                .reduce(ZERO, BigDecimal::add);
        WmsPackingProduct row = new WmsPackingProduct();
        row.setPackingProductId(old.getPackingProductId());
        row.setSendNum(send);
        row.setNonDirectDeliveryNum(rows.stream().map(sku -> q(sku.getNonDirectDeliveryNum())).reduce(ZERO, BigDecimal::add));
        row.setQualifiedNum(q(old.getQualifiedNum()).min(send));
        row.setPackingNum(q(old.getPackingNum()).min(send));
        return row;
    }

    /**
     * 不修改已出库或直发出库单；普通出库草稿按来源拣配或出运计划单剩余可发数量调整。
     */
    private SaleChangeShipmentPlan outboundTargets(SaleChangeShipmentPlan plan, Map<Long, WmsOutboundDeliveryBase> byId,
            Map<Long, WmsOutboundDeliveryProduct> parents, List<WmsOutboundDeliveryProductSku> skus,
            Map<String, SaleChangeQuantityTarget> packingBudgets, Map<String, SaleChangeQuantityTarget> invoiceBudgets) {
        List<WmsOutboundDeliveryProductSku> targets = new ArrayList<>();
        List<Long> pending = new ArrayList<>();
        for (WmsOutboundDeliveryProductSku old : skus.stream().sorted(Comparator
                .comparing((WmsOutboundDeliveryProductSku row) -> !completed(byId.get(parents.get(row.getOutboundDeliveryProductId())
                        .getBillId()).getBillStatus())).thenComparing(WmsOutboundDeliveryProductSku::getOutboundDeliveryProductSkuId)).toList()) {
            WmsOutboundDeliveryProduct parent = parents.get(old.getOutboundDeliveryProductId());
            WmsOutboundDeliveryBase head = byId.get(parent.getBillId());
            boolean fromPacking = Objects.equals(head.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue());
            boolean direct = Boolean.TRUE.equals(head.getIsFactoryDirect());
            Map<String, SaleChangeQuantityTarget> remaining = fromPacking ? packingBudgets : invoiceBudgets;
            String source = key(head.getSourceBillId(), parent.getSpuSnapshotId(), old.getSkuSnapshotId());
            String key = fromPacking ? source : deliveryKey(source, direct);
            SaleChangeQuantityTarget cap = remaining.get(key);
            if (cap == null) {
                throw inconsistent(old.getOutboundDeliveryProductSkuId(), "出库子行不能关联原出运或拣配预算");
            }
            boolean fixed = completed(head.getBillStatus()) || direct;
            // 未完成单据按来源单据剩余标品、赠品数量重新分配，并保留总数量上限；不能分别按旧预填数量截断。
            BigDecimal total = q(old.getNormalQuantity()).add(q(old.getGiveawayQuantity()))
                    .min(cap.firstQuantity().add(cap.secondQuantity()));
            BigDecimal n = fixed ? q(old.getNormalQuantity()) : q(old.getNormalQuantity()).min(total)
                    .min(cap.firstQuantity()).max(total.subtract(cap.secondQuantity()));
            BigDecimal g = fixed ? q(old.getGiveawayQuantity()) : total.subtract(n);
            consume(remaining, key, n, g);
            if (n.compareTo(q(old.getNormalQuantity())) == 0 && g.compareTo(q(old.getGiveawayQuantity())) == 0) {
                continue;
            }
            WmsOutboundDeliveryProductSku row = new WmsOutboundDeliveryProductSku();
            row.setOutboundDeliveryProductSkuId(old.getOutboundDeliveryProductSkuId());
            row.setOutboundDeliveryProductId(old.getOutboundDeliveryProductId());
            row.setNormalQuantity(n);
            row.setGiveawayQuantity(g);
            targets.add(row);
            if (Objects.equals(head.getApprovalStatus(), PcsFlowStateEnum.PENDING.getCode())) {
                pending.add(head.getBillId());
            }
        }
        Map<Integer, List<Long>> approvals = new HashMap<>(plan.approvals());
        if (!pending.isEmpty()) {
            approvals.put(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue(), pending.stream().distinct().sorted().toList());
        }
        // 产品合计包含同一产品下未变更的SKU，不能将其他SKU数量清零。
        Map<Long, WmsOutboundDeliveryProductSku> targetIndex = targets.stream()
                .collect(Collectors.toMap(WmsOutboundDeliveryProductSku::getOutboundDeliveryProductSkuId, Function.identity()));
        Map<Long, BigDecimal> sends = new HashMap<>();
        skus.forEach(old -> {
            WmsOutboundDeliveryProductSku row = targetIndex.getOrDefault(old.getOutboundDeliveryProductSkuId(), old);
            sends.merge(row.getOutboundDeliveryProductId(), q(row.getNormalQuantity()).add(q(row.getGiveawayQuantity())), BigDecimal::add);
        });
        List<WmsOutboundDeliveryProduct> productTargets = targets.stream().map(WmsOutboundDeliveryProductSku::getOutboundDeliveryProductId)
                .distinct().map(id -> {
                    WmsOutboundDeliveryProduct row = new WmsOutboundDeliveryProduct();
                    row.setOutboundDeliveryProductId(id);
                    row.setSendNum(sends.get(id));
                    WmsOutboundDeliveryProduct old = parents.get(id);
                    row.setPackingNum(q(old.getPackingNum()).min(sends.get(id)));
                    return row;
                }).toList();
        log.info("普通拣配单和出库单变更后的SKU数量已计算完成，packingSkuCount={}，outboundSkuCount={}", plan.packingSkus().size(), targets.size());
        return new SaleChangeShipmentPlan(plan.invoices(), plan.products(), plan.skuTargets(), plan.packingProducts(),
                plan.packingSkus(), productTargets, targets, approvals, List.of(), List.of(), List.of());
    }

    /**
     * 每个来源的标品和赠品可发数量只能分配一次；已完成下游单据数量超出来源可发数量时拒绝整份方案。
     */
    private void consume(Map<String, SaleChangeQuantityTarget> remaining, String key, BigDecimal normal, BigDecimal giveaway) {
        SaleChangeQuantityTarget old = remaining.get(key);
        if (normal.compareTo(old.firstQuantity()) > 0 || giveaway.compareTo(old.secondQuantity()) > 0) {
            throw inconsistent(key, "已执行子行超过冻结类别预算");
        }
        remaining.put(key, new SaleChangeQuantityTarget(0L, old.firstQuantity().subtract(normal), old.secondQuantity().subtract(giveaway)));
    }

    /**
     * 汇总同一级别、同一来源产品的可发数量。
     */
    private void add(Map<String, SaleChangeQuantityTarget> rows, String key, BigDecimal normal, BigDecimal giveaway) {
        SaleChangeQuantityTarget old = rows.getOrDefault(key, new SaleChangeQuantityTarget(0L, ZERO, ZERO));
        rows.put(key, new SaleChangeQuantityTarget(0L, old.firstQuantity().add(normal), old.secondQuantity().add(giveaway)));
    }

    /**
     * 根据来源单据ID、产品快照ID和SKU确定下游产品行。
     */
    private String key(Long bill, Long spu, Long sku) {
        return bill + ":" + spu + ":" + sku;
    }

    private String deliveryKey(String source, boolean direct) {
        return source + ":" + direct;
    }

    /**
     * 只有业务状态已完成，才将数量视为已经实际执行、必须保留的数量。
     */
    private boolean completed(Integer status) {
        return Objects.equals(status, BizOrderStatusEnum.COMPLETED.getValue());
    }

    /**
     * 整张出运计划单不含直发且没有未被冲销的出库数量时，记录需删除重建的单据；含直发的出运计划单保留原ID。
     */
    private SaleChangeShipmentPlan freezeInvoiceRebuilds(SaleChangeShipmentPlan plan,
            SaleChangeQuantityExecution execution, Map<Long, WmsPackingBase> heads, List<WmsOutboundDeliveryBase> outbounds) {
        List<Long> candidates = plan.invoices().stream().filter(row -> !completed(row.getBillStatus()))
                .map(row -> row.getInvoiceId()).toList();
        if (candidates.isEmpty()) {
            return plan;
        }
        // 检查整张出运计划单，包括本次未变更的产品；不能仅因某张拣配单没有直发就删除整套混合出运单据。
        List<WmsInvoiceProduct> allProducts = invoiceProductService.queryByOrderIdsForRebuild(candidates);
        Set<Long> ids = new HashSet<>(candidates);
        // 直发冻结量是销售备货的库存余额，不是本张出运计划单实际直发量；判断是否保留时，只看本批直发数量及其下游执行情况。
        allProducts.stream().filter(row -> !Objects.equals(row.getSaleId(), execution.sale().getReservationBillId())
                        || row.getSkuList().stream().anyMatch(sku -> q(sku.getDirectDeliveryNum()).signum() > 0))
                .map(WmsInvoiceProduct::getSourceInvoiceId).forEach(ids::remove);
        heads.values().stream().filter(row -> Boolean.TRUE.equals(row.getIsFactoryDirect()))
                .map(WmsPackingBase::getSourceOrderId).forEach(ids::remove);
        outbounds.stream().filter(row -> Boolean.TRUE.equals(row.getIsFactoryDirect())
                        || (!Objects.equals(row.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                        && !Objects.equals(row.getApprovalStatus(), PcsFlowStateEnum.PENDING.getCode())))
                .map(row -> invoiceId(row, heads)).forEach(ids::remove);
        if (ids.isEmpty()) {
            return plan;
        }
        Set<Long> packingIds = heads.values().stream().filter(row -> ids.contains(row.getSourceOrderId()))
                .map(WmsPackingBase::getPackingId).collect(Collectors.toSet());
        checkRebuildDocuments(ids, packingIds);
        Map<Integer, List<Long>> approvals = new HashMap<>(plan.approvals());
        List<Long> pending = new ArrayList<>(approvals.getOrDefault(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue(), List.of()));
        outbounds.stream().filter(row -> ids.contains(invoiceId(row, heads))
                        && Objects.equals(row.getApprovalStatus(), PcsFlowStateEnum.PENDING.getCode()))
                .map(WmsOutboundDeliveryBase::getBillId).forEach(pending::add);
        if (!pending.isEmpty()) {
            approvals.put(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue(), pending.stream().distinct().sorted().toList());
        }
        List<Long> invoicePending = new ArrayList<>(approvals.getOrDefault(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), List.of()));
        plan.invoices().stream().filter(row -> ids.contains(row.getInvoiceId())
                        && Objects.equals(row.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .map(row -> row.getInvoiceId()).forEach(invoicePending::add);
        if (!invoicePending.isEmpty()) {
            approvals.put(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), invoicePending.stream().distinct().sorted().toList());
        }
        log.info("需删除重建的普通出运计划单列表已确定，saleId={}，invoiceIds={}", execution.sale().getReservationBillId(), ids);
        return new SaleChangeShipmentPlan(plan.invoices(), plan.products(), plan.skuTargets(), plan.packingProducts(),
                plan.packingSkus(), plan.outboundProducts(), plan.outboundSkus(), approvals, ids.stream().sorted().toList(), List.of(), List.of());
    }

    private Long invoiceId(WmsOutboundDeliveryBase outbound, Map<Long, WmsPackingBase> packings) {
        return Objects.equals(outbound.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                ? packings.get(outbound.getSourceBillId()).getSourceOrderId() : outbound.getSourceBillId();
    }

    /**
     * 调用原删除方法前核对外部单据引用，防止删除已完成报关数据或仍被保留拣配单引用的检验单。
     */
    private void checkRebuildDocuments(Set<Long> invoiceIds, Set<Long> packingIds) {
        List<WmsDeclarationDocumentsBase> documents = declarationService.list(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .and(query -> query.eq(WmsDeclarationDocumentsBase::getSourceOrderType, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())
                        .in(WmsDeclarationDocumentsBase::getSourceOrderId, invoiceIds)
                        .or(!packingIds.isEmpty(), child -> child.eq(WmsDeclarationDocumentsBase::getSourceOrderType,
                                BizSourceBillTypeEnum.PACKING_SHEET.getValue()).in(WmsDeclarationDocumentsBase::getSourceOrderId, packingIds))));
        if (documents.stream().anyMatch(row -> !Objects.equals(row.getDocumentStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                || Boolean.TRUE.equals(row.getIsMerged()) || JHLongUtil.isNotNullOrZero(row.getParentId()))) {
            throw new ServiceException(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
        }
        if (packingIds.isEmpty()) {
            return;
        }
        List<WmsOutQualityInspectionProduct> inspectionProducts = inspectionProductService.list(
                new LambdaQueryWrapper<WmsOutQualityInspectionProduct>().in(WmsOutQualityInspectionProduct::getSourceBillId, packingIds));
        if (!inspectionProducts.isEmpty() && inspectionProductService.list(new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                .in(WmsOutQualityInspectionProduct::getInspectionId,
                        inspectionProducts.stream().map(WmsOutQualityInspectionProduct::getInspectionId).distinct().toList()))
                .stream().anyMatch(row -> !packingIds.contains(row.getSourceBillId()))) {
            throw new ServiceException(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
        }
    }

    /**
     * 兼容历史空数量。
     */
    private BigDecimal q(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    /**
     * 来源不匹配或可发数量不足时拒绝整份方案。
     */

    private ServiceException inconsistent(Object id, String reason) {
        ServiceException exception = new ServiceException(CommonErrorCode.OPERATION_ERROR);
        exception.initCause(new IllegalStateException("销售变更处理异常，id=" + id + "，reason=" + reason));
        return exception;
    }
}
