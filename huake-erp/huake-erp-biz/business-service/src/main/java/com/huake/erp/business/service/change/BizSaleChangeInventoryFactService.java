package com.huake.erp.business.service.change;

import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.entity.BizFactoryInvoiceProduct;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.internal.model.SaleChangeEntryLine;
import com.huake.erp.business.internal.model.SaleChangeQuantityFacts;
import com.huake.erp.business.internal.model.SaleChangeQuantityGroup;
import com.huake.erp.business.internal.model.SaleChangeQuantitySource;
import com.huake.erp.business.internal.model.SaleChangeReceiptFact;
import com.huake.erp.business.internal.model.SaleChangeSupplyFacts;
import com.huake.erp.business.internal.model.SaleChangeSupplyLine;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.wms.api.dto.ActualReceiptBatchQueryReqDto;
import com.huake.erp.wms.api.dto.ActualReceiptQueryItemDto;
import com.huake.erp.wms.api.dto.ActualReceiptRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.CommitmentReleaseSourceQueryItemDto;
import com.huake.erp.wms.api.dto.CommitmentReleaseSourceRespDto;
import com.huake.erp.wms.api.dto.CommitmentReleaseSourcesBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InboundBillInfoDto;
import com.huake.erp.wms.api.dto.InventoryCommitmentSummaryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InventoryCommitmentSummaryQueryItemDto;
import com.huake.erp.wms.api.dto.InventoryCommitmentSummaryRespDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillProductInfoDto;
import com.huake.erp.wms.service.EntryConfirmFactService;
import com.huake.erp.wms.service.InvoiceOutboundQuantityRecordService;
import com.huake.erp.wms.internal.model.InvoiceOutboundQuantityBackfill;
import com.huake.erp.wms.internal.model.InvoiceOutboundQuantityLine;
import com.huake.erp.wms.service.EntryConfirmFactService.FrozenEntryLine;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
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
 * 将ERP供货来源与WMS已入库、销售占用、分配及出库数量逐项核对，整个过程只查询、不写数据。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class BizSaleChangeInventoryFactService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    @Resource
    private BizSaleChangeSupplyFactService supplyFactService;
    @Resource
    private EntryConfirmFactService confirmFactService;
    @Resource
    private WmsInvRemoteQueryService queryService;
    @Resource
    private BizSaleChangeQuantityGateService gateService;
    @Resource
    private BizProductSkuSnapshotService skuSnapshotService;
    @Resource
    private InvoiceOutboundQuantityRecordService outboundQuantities;

    /**
     * 读取本次受影响销售产品的全部供货来源；产品快照必须唯一对应当前正式销售单中的产品行。
     *
     * @param sale 已核对的原销售订单类型和ID
     * @param saleLinesBySnapshot 销售产品快照ID到原销售产品行ID的对应关系
     * @return 已核对数量的供货计划分组、实收明细及本销售全部库存相关数据
     */
    public SaleChangeQuantityFacts load(ReservationBillInfoDto sale, Map<Long, Long> saleLinesBySnapshot) {
        // 1. 批量读取供货来源，再分别查询采购、生产和委外入库最近一次确认时保存的请求。
        SaleChangeSupplyFacts all = supplyFactService.load(sale.getReservationBillType(), sale.getReservationBillId());
        gateService.rejectOriginalTasks(sale.getReservationBillType(), sale.getReservationBillId(),
                new SaleChangeQuantityFacts(all, List.of(), List.of(), List.of(), List.of()), null);
        Map<Long, BizSupplyPlanProductSku> sourceSkus = sourceSkus(all, saleLinesBySnapshot.keySet());
        SaleChangeSupplyFacts supply = affectedSupply(all, saleLinesBySnapshot.keySet(), sourceSkus);
        Map<String, List<FrozenEntryLine>> frozen = new HashMap<>();
        loadFrozen(supply, BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), frozen);
        loadFrozen(supply, BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(), frozen);
        loadFrozen(supply, BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue(), frozen);
        Map<Long, Long> sourceSaleLines = sourceSaleLines(supply, sourceSkus, saleLinesBySnapshot);
        List<OutboundExecutionInventoryRespDto> allOutbound = loadOutbound(sale);
        List<InvoiceOutboundQuantityBackfill> backfills = outboundQuantities.previewBackfill(sale, allOutbound);
        List<OutboundExecutionInventoryRespDto> outbound = allOutbound.stream()
                .filter(row -> saleLinesBySnapshot.containsValue(row.getSourceLineId())).toList();
        // 2. 每条原入库成本记录只计一次；销售占用释放后生成的公共库存记录不能当作新增入库。
        List<SaleChangeReceiptFact> receipts = receipts(supply, frozen, sourceSaleLines, sale);
        receipts = fillOwnership(receipts, supply, sourceSkus, sourceSaleLines, sale);
        List<InventoryCommitmentSummaryRespDto> commitments = commitments(supply, saleLinesBySnapshot, sale);
        // 3. 对旧混合出运单，只加上已核对但尚未记入ERP的直发出库数量；保留原记录并核对出库总量。
        List<SaleChangeQuantityGroup> groups = groups(supply, saleLinesBySnapshot, receipts, outbound, sourceSkus);
        groups = projectBackfill(groups, backfills);
        validateOutbound(groups, outbound);
        validateInventoryBuckets(groups, commitments);
        log.info("销售供货、入库、库存占用和出库数量核对通过，saleId={}，groupCount={}，receiptCount={}",
                sale.getReservationBillId(), groups.size(), receipts.size());
        return new SaleChangeQuantityFacts(supply, groups, receipts, outbound, commitments, backfills);
    }

    private void loadFrozen(SaleChangeSupplyFacts supply, Integer type, Map<String, List<FrozenEntryLine>> result) {
        List<Long> ids = supply.entries().stream().filter(line -> Objects.equals(line.entryType(), type))
                .map(SaleChangeEntryLine::entryId).distinct().toList();
        confirmFactService.latestConfirmedLinesBatch(SecurityUtil.getSimpleUser().getOrgId(), type, ids)
                .forEach((id, lines) -> result.put(entryKey(type, id), lines));
    }

    private List<OutboundExecutionInventoryRespDto> loadOutbound(ReservationBillInfoDto sale) {
        OutboundExecutionInventoryBatchQueryReqDto request = new OutboundExecutionInventoryBatchQueryReqDto();
        request.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
        BusinessBillInfoDto source = new BusinessBillInfoDto();
        source.setBusinessBillType(sale.getReservationBillType());
        source.setBusinessBillId(sale.getReservationBillId());
        source.setBusinessBillCode(sale.getReservationBillCode());
        source.setBusinessBillCreatorId(sale.getReservationBillCreatorId());
        request.setSourceBill(source);
        // 旧出库单可能含本次未变更的产品，先核对整张出库单，再筛选本次受影响的销售产品。
        request.setIncludeClosed(Boolean.TRUE);
        return queryService.outboundExecutionInventoryBatchQuery(request);
    }

    private List<SaleChangeQuantityGroup> projectBackfill(List<SaleChangeQuantityGroup> groups,
                                                         List<InvoiceOutboundQuantityBackfill> backfills) {
        Map<Long, List<InvoiceOutboundQuantityLine>> bySku = backfills.stream().flatMap(record -> record.lines().stream())
                .collect(Collectors.groupingBy(InvoiceOutboundQuantityLine::supplySkuId));
        return groups.stream().map(group -> {
            List<InvoiceOutboundQuantityLine> lines = bySku.getOrDefault(group.productSkuId(), List.of());
            if (lines.stream().anyMatch(line -> !Objects.equals(line.saleProductId(), group.saleProductId())
                    || !Objects.equals(line.skuPdId(), group.skuPdId()) || !Objects.equals(line.stockUp(), group.stockUpType()))) {
                throw inconsistent(group.productSkuId(), "旧直发补记来源不属于原数量组");
            }
            BigDecimal normal = lines.stream().map(InvoiceOutboundQuantityLine::normal).reduce(ZERO, BigDecimal::add);
            BigDecimal gift = lines.stream().map(InvoiceOutboundQuantityLine::giveaway).reduce(ZERO, BigDecimal::add);
            return new SaleChangeQuantityGroup(group.planId(), group.submitDate(), group.productSkuId(), group.saleProductId(),
                    group.skuPdId(), group.stockUpType(), group.normalQuantity(), group.giveawayQuantity(),
                    group.normalOutboundQuantity().add(normal), group.giveawayOutboundQuantity().add(gift),
                    group.directQuantity(), group.directOutboundQuantity(), group.completedFactoryReference(), group.sources());
        }).toList();
    }

    /**
     * 在来源订单关联的供货计划中，唯一匹配产品、SKU及备货方式；采购等下游单据继续使用各自的产品快照。
     */
    private Map<Long, BizSupplyPlanProductSku> sourceSkus(SaleChangeSupplyFacts supply, Set<Long> saleSnapshots) {
        Set<Long> affectedProducts = supply.products().stream().filter(row -> saleSnapshots.contains(row.getSpuSnapshotId()))
                .map(BizSupplyPlanProduct::getProductId).collect(Collectors.toSet());
        Set<Long> affectedPlans = supply.products().stream().filter(row -> affectedProducts.contains(row.getProductId()))
                .map(BizSupplyPlanProduct::getSupplyPlanId).collect(Collectors.toSet());
        List<Long> snapshotIds = supply.supplies().stream().map(SaleChangeSupplyLine::skuSnapshotId).distinct().toList();
        Map<Long, BizProductSkuSnapshot> snapshots = skuSnapshotService.querySkuSnapshotByIds(snapshotIds).stream()
                .collect(Collectors.toMap(BizProductSkuSnapshot::getSkuSnapshotId, Function.identity()));
        Map<String, List<BizSupplyPlanProductSku>> byIdentity = new HashMap<>();
        Map<String, List<BizSupplyPlanProductSku>> bySnapshot = new HashMap<>();
        supply.products().forEach(product -> product.getSkuList().forEach(sku -> {
            bySnapshot.computeIfAbsent(sourceKey(product.getSupplyPlanId(), product.getSpuSnapshotId(),
                    sku.getSkuSnapshotId(), sku.getStockUp()), ignored -> new ArrayList<>()).add(sku);
            byIdentity.computeIfAbsent(sourceKey(product.getSupplyPlanId(), product.getPdId(),
                    sku.getSkuPdId(), sku.getStockUp()), ignored -> new ArrayList<>()).add(sku);
        }));
        Map<Long, BizSupplyPlanProductSku> result = new HashMap<>();
        for (SaleChangeSupplyLine source : supply.supplies()) {
            if (!affectedPlans.contains(source.planId())) {
                continue;
            }
            BizProductSkuSnapshot snapshot = snapshots.get(source.skuSnapshotId());
            if (snapshot == null || !Objects.equals(snapshot.getSpuSnapshotId(), source.spuSnapshotId())
                    || !Objects.equals(snapshot.getOrgId(), SecurityUtil.getSimpleUser().getOrgId())
                    || !JHLongUtil.isNotNullOrZero(snapshot.getPdId()) || !JHLongUtil.isNotNullOrZero(snapshot.getSkuPdId())) {
                throw inconsistent(source.productId(), "来源产品快照缺失或不属于当前组织");
            }
            List<BizSupplyPlanProductSku> matches = bySnapshot.getOrDefault(
                    sourceKey(source.planId(), source.spuSnapshotId(), source.skuSnapshotId(), source.stockUpType()), List.of());
            if (matches.isEmpty()) {
                matches = byIdentity.getOrDefault(
                        sourceKey(source.planId(), snapshot.getPdId(), snapshot.getSkuPdId(), source.stockUpType()), List.of());
            }
            if (!matches.isEmpty() && matches.stream().noneMatch(sku -> affectedProducts.contains(sku.getProductId()))) {
                continue;
            }
            if (matches.size() != 1) {
                throw inconsistent(source.productId(), "来源不能唯一关联计划SKU及备货方式");
            }
            result.put(source.productId(), matches.get(0));
        }
        return result;
    }

    /**
     * 先按已查到的供货计划产品行筛选本次受影响来源，再按来源订单的产品快照匹配工厂发货和入库明细。
     */
    private SaleChangeSupplyFacts affectedSupply(SaleChangeSupplyFacts all, Set<Long> saleSnapshots,
                                                 Map<Long, BizSupplyPlanProductSku> sourceSkus) {
        List<BizSupplyPlanProduct> products = all.products().stream()
                .filter(row -> saleSnapshots.contains(row.getSpuSnapshotId())).toList();
        List<SaleChangeSupplyLine> sources = all.supplies().stream()
                .filter(row -> sourceSkus.containsKey(row.productId())).toList();
        Set<String> identities = sources.stream().map(row -> sourceKey(row.orderId(), row.spuSnapshotId(),
                row.skuSnapshotId(), row.orderType())).collect(Collectors.toSet());
        Set<String> entryIds = all.entries().stream().filter(row -> identities.contains(
                sourceKey(row.sourceOrderId(), row.spuSnapshotId(), row.skuSnapshotId(), row.sourceOrderType())))
                .map(row -> entryKey(row.entryType(), row.entryId())).collect(Collectors.toSet());
        // 实收接口按单据返回全部产品行，先保留同单明细，再按来源筛选受影响的实收。
        List<SaleChangeEntryLine> entries = all.entries().stream()
                .filter(row -> entryIds.contains(entryKey(row.entryType(), row.entryId()))).toList();
        Map<Long, Long> factorySources = all.factories().stream().collect(Collectors.toMap(
                BizFactoryInvoiceOrder::getNoticeId, BizFactoryInvoiceOrder::getSourceOrderId));
        List<BizFactoryInvoiceProduct> factoryProducts = all.factoryProducts().stream().filter(row -> identities.contains(
                sourceKey(factorySources.get(row.getNoticeId()), row.getSpuSnapshotId(), row.getSkuSnapshotId(),
                        BizSourceBillTypeEnum.PURCHASE_ORDER.getValue()))).toList();
        return new SaleChangeSupplyFacts(all.plans(), products, sources, entries, all.factories(), factoryProducts);
    }

    private Map<Long, Long> sourceSaleLines(SaleChangeSupplyFacts supply, Map<Long, BizSupplyPlanProductSku> sourceSkus,
                                           Map<Long, Long> saleLines) {
        Map<Long, Long> snapshots = supply.products().stream().collect(Collectors.toMap(
                BizSupplyPlanProduct::getProductId, BizSupplyPlanProduct::getSpuSnapshotId));
        Map<Long, Long> result = new HashMap<>();
        for (SaleChangeSupplyLine source : supply.supplies()) {
            Long saleLine = saleLines.get(snapshots.get(sourceSkus.get(source.productId()).getProductId()));
            if (!JHLongUtil.isNotNullOrZero(saleLine)) {
                throw inconsistent(source.productId(), "来源计划原行无法关联正式销售原行");
            }
            result.put(source.productId(), saleLine);
        }
        return result;
    }

    private String sourceKey(Long orderId, Long productId, Long skuId, Integer type) {
        return orderId + ":" + productId + ":" + skuId + ":" + type;
    }

    private List<SaleChangeReceiptFact> receipts(SaleChangeSupplyFacts supply,
                                                Map<String, List<FrozenEntryLine>> frozen,
                                                Map<Long, Long> saleLines, ReservationBillInfoDto sale) {
        Map<String, SaleChangeEntryLine> entries = new LinkedHashMap<>();
        supply.entries().forEach(line -> entries.putIfAbsent(entryKey(line.entryType(), line.entryId()), line));
        List<ActualReceiptQueryItemDto> items = new ArrayList<>();
        entries.forEach((key, line) -> {
            ActualReceiptQueryItemDto item = new ActualReceiptQueryItemDto();
            item.setRequestKey(key);
            InboundBillInfoDto bill = new InboundBillInfoDto();
            bill.setInboundBillType(line.entryType());
            bill.setInboundBillId(line.entryId());
            item.setInboundBill(bill);
            items.add(item);
        });
        Map<String, SaleChangeEntryLine> entryLines = supply.entries().stream().collect(Collectors.toMap(
                line -> entryKey(line.entryType(), line.entryId()) + ":" + line.productId(), Function.identity()));
        Map<String, FrozenEntryLine> frozenLines = new HashMap<>();
        frozen.forEach((key, lines) -> lines.forEach(line -> {
            if (frozenLines.putIfAbsent(key + ":" + line.lineId(), line) != null) {
                throw inconsistent(line.lineId(), "确认报文实收行重复");
            }
        }));
        Map<String, List<SaleChangeSupplyLine>> sourceLines = supply.supplies().stream().collect(Collectors.groupingBy(
                line -> sourceKey(line.orderId(), line.spuSnapshotId(), line.skuSnapshotId(), line.orderType())));
        Map<Long, List<ActualReceiptRespDto>> byReceipt = new LinkedHashMap<>();
        Set<String> factKeys = new HashSet<>();
        for (int from = 0; from < items.size(); from += 500) {
            ActualReceiptBatchQueryReqDto request = new ActualReceiptBatchQueryReqDto();
            request.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
            request.setItems(items.subList(from, Math.min(from + 500, items.size())));
            for (ActualReceiptRespDto row : queryService.actualReceiptBatchQuery(request)) {
                if (!Boolean.TRUE.equals(row.getFound()) || !entries.containsKey(row.getRequestKey())
                        || !JHLongUtil.isNotNullOrZero(row.getWmsInboundReceiptDetailId())
                        || row.getCostFactKey() == null || !factKeys.add(row.getOperationId() + ":" + row.getCostFactKey())) {
                    throw inconsistent(row.getRequestKey(), "实收身份缺失或成本事实重复");
                }
                byReceipt.computeIfAbsent(row.getWmsInboundReceiptDetailId(), ignored -> new ArrayList<>()).add(row);
            }
        }
        List<SaleChangeReceiptFact> result = new ArrayList<>();
        Map<String, BigDecimal> confirmedAmounts = new HashMap<>();
        for (Map.Entry<Long, List<ActualReceiptRespDto>> entry : byReceipt.entrySet()) {
            ActualReceiptRespDto row = entry.getValue().get(0);
            SaleChangeEntryLine head = entries.get(row.getRequestKey());
            SaleChangeEntryLine line = resolveEntry(entryLines, frozen, frozenLines, head, row);
            if (!sourceLines.containsKey(sourceKey(line.sourceOrderId(), line.spuSnapshotId(),
                    line.skuSnapshotId(), line.sourceOrderType()))) {
                continue;
            }
            SaleChangeSupplyLine source = resolveSource(sourceLines, frozenLines, line, row);
            BigDecimal net = ZERO;
            BigDecimal dedicated = ZERO;
            for (ActualReceiptRespDto slice : entry.getValue()) {
                if (!Objects.equals(slice.getRequestKey(), row.getRequestKey())
                        || !Objects.equals(slice.getExecutionLineId(), row.getExecutionLineId())
                        || !Objects.equals(slice.getWarehouseType(), row.getWarehouseType())
                        || !Objects.equals(slice.getPdId(), row.getPdId())
                        || !Objects.equals(slice.getSkuPdId(), row.getSkuPdId())
                        || !Objects.equals(slice.getBusinessLineId(), row.getBusinessLineId())
                        || slice.getQuantity() == null || slice.getQuantity().signum() < 0
                        || !Set.of(3, 4).contains(slice.getActionType())) {
                    throw inconsistent(entry.getKey(), "同实收切片身份或数量不一致");
                }
                BigDecimal quantity = slice.getActionType() == 3 ? slice.getQuantity() : slice.getQuantity().negate();
                net = net.add(quantity);
                if (Objects.equals(slice.getCostScopeType(), 1)
                        && Objects.equals(slice.getRelatedOrderType(), sale.getReservationBillType())
                        && Objects.equals(slice.getRelatedOrderId(), sale.getReservationBillId())
                        && Objects.equals(slice.getRelatedOrderLineId(), saleLines.get(source.productId()))) {
                    dedicated = dedicated.add(quantity);
                }
            }
            if (net.signum() < 0 || dedicated.signum() < 0 || dedicated.compareTo(net) > 0) {
                throw inconsistent(entry.getKey(), "实收及冲销切片未核平");
            }
            confirmedAmounts.merge(entryKey(line.entryType(), line.entryId()) + ":" + line.productId(), net, BigDecimal::add);
            // 只查询曾为本销售保留库存的入库实收明细，不能混入其他销售或公共入库记录。
            if (dedicated.signum() > 0) {
                result.add(new SaleChangeReceiptFact(source.productId(), line.entryType(), line.entryId(), line.productId(),
                        entry.getKey(), row.getWarehouseType(), dedicated, dedicated, ZERO, ZERO));
            }
        }
        for (SaleChangeEntryLine line : supply.entries()) {
            if (sourceLines.containsKey(sourceKey(line.sourceOrderId(), line.spuSnapshotId(),
                    line.skuSnapshotId(), line.sourceOrderType()))
                    && Objects.equals(line.billStatus(), BizOrderStatusEnum.COMPLETED.getValue())
                    && quantity(line.receivedQuantity()).compareTo(confirmedAmounts.getOrDefault(
                            entryKey(line.entryType(), line.entryId()) + ":" + line.productId(), ZERO)) != 0) {
                throw inconsistent(line.productId(), "完成入库数量与WMS实收切片不完整或未核平");
            }
        }
        return result;
    }

    private SaleChangeEntryLine resolveEntry(Map<String, SaleChangeEntryLine> entries,
                                             Map<String, List<FrozenEntryLine>> frozen, Map<String, FrozenEntryLine> frozenLines,
                                             SaleChangeEntryLine head, ActualReceiptRespDto receipt) {
        FrozenEntryLine confirmed = frozenLines.get(receipt.getRequestKey() + ":" + receipt.getExecutionLineId());
        if (!frozen.getOrDefault(receipt.getRequestKey(), List.of()).isEmpty() && confirmed == null) {
            throw inconsistent(receipt.getWmsInboundReceiptDetailId(), "实收行未命中最近确认报文");
        }
        if (confirmed != null && (!Objects.equals(confirmed.pdId(), receipt.getPdId())
                || !Objects.equals(confirmed.skuPdId(), receipt.getSkuPdId()))) {
            throw inconsistent(receipt.getWmsInboundReceiptDetailId(), "实收产品或SKU与冻结确认报文不符");
        }
        Long productId = confirmed == null ? receipt.getExecutionLineId() : confirmed.productId();
        SaleChangeEntryLine row = entries.get(entryKey(head.entryType(), head.entryId()) + ":" + productId);
        if (row == null) {
            throw inconsistent(productId, "实收原入库行不存在");
        }
        return row;
    }

    private SaleChangeSupplyLine resolveSource(Map<String, List<SaleChangeSupplyLine>> sources,
                                               Map<String, FrozenEntryLine> frozenLines,
                                               SaleChangeEntryLine entry, ActualReceiptRespDto receipt) {
        FrozenEntryLine confirmed = frozenLines.get(receipt.getRequestKey() + ":" + receipt.getExecutionLineId());
        Long sourceId = confirmed == null ? receipt.getBusinessLineId() : confirmed.sourceLineId();
        List<SaleChangeSupplyLine> candidates = sources.getOrDefault(sourceKey(entry.sourceOrderId(),
                        entry.spuSnapshotId(), entry.skuSnapshotId(), entry.sourceOrderType()), List.of()).stream()
                .filter(source -> !JHLongUtil.isNotNullOrZero(sourceId) || Objects.equals(source.productId(), sourceId)).toList();
        if (candidates.size() != 1) {
            throw inconsistent(entry.productId(), "入库来源订单内产品与SKU不唯一");
        }
        return candidates.get(0);
    }

    private List<SaleChangeReceiptFact> fillOwnership(List<SaleChangeReceiptFact> receipts, SaleChangeSupplyFacts supply,
                                                     Map<Long, BizSupplyPlanProductSku> skus, Map<Long, Long> saleLines,
                                                     ReservationBillInfoDto sale) {
        Map<Long, SaleChangeSupplyLine> sources = supply.supplies().stream()
                .collect(Collectors.toMap(SaleChangeSupplyLine::productId, Function.identity()));
        Map<Long, BizSupplyPlanProduct> parents = supply.products().stream()
                .collect(Collectors.toMap(BizSupplyPlanProduct::getProductId, Function.identity()));
        List<CommitmentReleaseSourceQueryItemDto> items = new ArrayList<>();
        for (SaleChangeReceiptFact receipt : receipts) {
            if (receipt.warehouseType() == 4) {
                continue;
            }
            SaleChangeSupplyLine source = sources.get(receipt.sourceProductId());
            BizSupplyPlanProductSku sku = skus.get(receipt.sourceProductId());
            CommitmentReleaseSourceQueryItemDto item = new CommitmentReleaseSourceQueryItemDto();
            item.setRequestKey(String.valueOf(receipt.receiptId()));
            item.setReservationBillProduct(reservationProduct(saleLines.get(source.productId())));
            item.setPdId(parents.get(sku.getProductId()).getPdId());
            item.setSkuPdId(sku.getSkuPdId());
            item.setStockUpType(source.stockUpType());
            item.setWarehouseType(receipt.warehouseType());
            item.setInboundReceiptDetailIds(List.of(receipt.receiptId()));
            items.add(item);
        }
        CommitmentReleaseSourcesBatchQueryReqDto request = new CommitmentReleaseSourcesBatchQueryReqDto();
        request.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
        request.setReservationBill(sale);
        request.setItems(items);
        Map<Long, CommitmentReleaseSourceRespDto> ownership = queryService.commitmentReleaseSourcesBatchQuery(request).stream()
                .collect(Collectors.toMap(CommitmentReleaseSourceRespDto::getInboundReceiptDetailId, Function.identity()));
        return receipts.stream().map(receipt -> {
            CommitmentReleaseSourceRespDto row = ownership.get(receipt.receiptId());
            if (receipt.warehouseType() != 4 && (row == null
                    || row.getOwnershipQuantity().compareTo(receipt.receivedQuantity()) > 0
                    || row.getEffectiveAllocationQuantity().compareTo(row.getOwnershipQuantity()) > 0)) {
                throw inconsistent(receipt.receiptId(), "实收归属或有效分配未核平");
            }
            return row == null ? receipt : new SaleChangeReceiptFact(receipt.sourceProductId(), receipt.entryType(), receipt.entryId(),
                    receipt.entryProductId(), receipt.receiptId(), receipt.warehouseType(), receipt.receivedQuantity(),
                    row.getOwnershipQuantity(), row.getEffectiveAllocationQuantity(), row.getGuardedQuantity());
        }).toList();
    }

    private List<InventoryCommitmentSummaryRespDto> commitments(SaleChangeSupplyFacts supply,
                                                               Map<Long, Long> saleLines, ReservationBillInfoDto sale) {
        Map<String, InventoryCommitmentSummaryQueryItemDto> items = new LinkedHashMap<>();
        for (BizSupplyPlanProduct product : supply.products()) {
            for (BizSupplyPlanProductSku sku : product.getSkuList()) {
                // 尚未选择备货方式的草稿产品行没有对应的库存占用记录。
                if (Objects.isNull(sku.getStockUp())) {
                    continue;
                }
                for (int warehouse : sku.getStockUp() == 0 ? List.of(1) : List.of(1, 2, 3, 4)) {
                    InventoryCommitmentSummaryQueryItemDto item = new InventoryCommitmentSummaryQueryItemDto();
                    Long saleLine = saleLines.get(product.getSpuSnapshotId());
                    item.setRequestKey(bucket(saleLine, sku.getSkuPdId(), sku.getStockUp(), warehouse));
                    item.setReservationBill(sale);
                    item.setReservationBillProduct(reservationProduct(saleLine));
                    item.setPdId(product.getPdId());
                    item.setSkuPdId(sku.getSkuPdId());
                    item.setStockUpType(sku.getStockUp());
                    item.setWarehouseType(warehouse);
                    items.putIfAbsent(item.getRequestKey(), item);
                }
            }
        }
        List<InventoryCommitmentSummaryQueryItemDto> rows = new ArrayList<>(items.values());
        List<InventoryCommitmentSummaryRespDto> result = new ArrayList<>();
        for (int from = 0; from < rows.size(); from += 500) {
            InventoryCommitmentSummaryBatchQueryReqDto request = new InventoryCommitmentSummaryBatchQueryReqDto();
            request.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
            List<InventoryCommitmentSummaryQueryItemDto> batch = rows.subList(from, Math.min(from + 500, rows.size()));
            request.setItems(batch);
            List<InventoryCommitmentSummaryRespDto> responses = queryService.inventoryCommitmentSummaryBatchQuery(request);
            Set<String> expected = batch.stream().map(InventoryCommitmentSummaryQueryItemDto::getRequestKey).collect(Collectors.toSet());
            Set<String> actual = new HashSet<>();
            for (InventoryCommitmentSummaryRespDto response : responses) {
                if (!expected.contains(response.getRequestKey()) || !actual.add(response.getRequestKey())
                        || !"NORMAL".equals(response.getDataStatus()) || response.getCurrentOccupiedQty() == null) {
                    throw inconsistent(response.getRequestKey(), "承诺桶响应异常");
                }
            }
            if (!actual.equals(expected)) {
                throw inconsistent("承诺查询", "响应漏行");
            }
            result.addAll(responses);
        }
        return result;
    }

    private List<SaleChangeQuantityGroup> groups(SaleChangeSupplyFacts supply, Map<Long, Long> saleLines,
                                                List<SaleChangeReceiptFact> receipts,
                                                List<OutboundExecutionInventoryRespDto> outbound,
                                                Map<Long, BizSupplyPlanProductSku> sourceSkus) {
        Map<Long, BizSupplyPlanBase> plans = supply.plans().stream()
                .collect(Collectors.toMap(BizSupplyPlanBase::getId, Function.identity()));
        Map<Long, BigDecimal> direct = directQuantities(supply, receipts);
        Set<Long> factoryReferences = direct.keySet();
        Map<Long, List<OutboundExecutionInventoryRespDto>> outboundByReceipt = outbound.stream()
                .filter(row -> JHLongUtil.isNotNullOrZero(row.getInboundReceiptDetailId()))
                .collect(Collectors.groupingBy(OutboundExecutionInventoryRespDto::getInboundReceiptDetailId));
        Map<Long, List<SaleChangeReceiptFact>> receiptsBySource = receipts.stream()
                .collect(Collectors.groupingBy(SaleChangeReceiptFact::sourceProductId));
        Map<Long, List<SaleChangeSupplyLine>> sourcesByGroup = supply.supplies().stream()
                .collect(Collectors.groupingBy(source -> sourceSkus.get(source.productId()).getProductSkuId()));
        List<SaleChangeQuantityGroup> result = new ArrayList<>();
        for (BizSupplyPlanProduct product : supply.products()) {
            BizSupplyPlanBase plan = plans.get(product.getSupplyPlanId());
            if (!Set.of(BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue()).contains(plan.getStatus())) {
                continue;
            }
            for (BizSupplyPlanProductSku sku : product.getSkuList()) {
                List<SaleChangeSupplyLine> sources = sourcesByGroup.getOrDefault(sku.getProductSkuId(), List.of());
                List<SaleChangeQuantitySource> quantities = new ArrayList<>();
                BigDecimal directTotal = ZERO;
                BigDecimal directOutbound = ZERO;
                boolean hasFactory = false;
                for (SaleChangeSupplyLine source : sources) {
                    BigDecimal protectedDirect = direct.getOrDefault(source.productId(), ZERO);
                    List<SaleChangeReceiptFact> sourceReceipts = receiptsBySource.getOrDefault(source.productId(), List.of());
                    directOutbound = directOutbound.add(sourceReceipts.stream().filter(receipt -> receipt.warehouseType() == 4)
                            .flatMap(receipt -> outboundByReceipt.getOrDefault(receipt.receiptId(), List.of()).stream())
                            .map(row -> quantity(row.getOutboundQty())).reduce(ZERO, BigDecimal::add));
                    quantities.add(sourceQuantity(source, protectedDirect, sourceReceipts, outboundByReceipt));
                    directTotal = directTotal.add(protectedDirect);
                    hasFactory |= factoryReferences.contains(source.productId());
                }
                if (Objects.equals(sku.getStockUp(), 0)) {
                    quantities.add(new SaleChangeQuantitySource(sku.getProductSkuId(), sku.totalPlannedQuantity(),
                            sku.totalPlannedQuantity(), sku.totalOutboundQuantity(),
                            sku.totalPlannedQuantity().subtract(sku.totalOutboundQuantity()),
                            sku.totalPlannedQuantity().subtract(sku.totalOutboundQuantity()), ZERO));
                }
                result.add(new SaleChangeQuantityGroup(plan.getId(), plan.getSubmitDate(), sku.getProductSkuId(),
                        saleLines.get(product.getSpuSnapshotId()), sku.getSkuPdId(), sku.getStockUp(),
                        quantity(sku.getSkuNormalQuantity()), quantity(sku.getSkuGiveawayQuantity()),
                        quantity(sku.getNormalOutboundQuantity()), quantity(sku.getGiveawayOutboundQuantity()),
                        directTotal, directOutbound, hasFactory, quantities));
            }
        }
        return result;
    }

    /**
     * 汇总一个供货来源的普通入库数量、已出库保留数量及允许释放数量；直发出库数量按供货计划SKU另行汇总。
     *
     * @param source 当前供货来源
     * @param protectedDirect 已完成直发必须保留的数量
     * @param sourceReceipts 该来源对应的入库实收明细及数量
     * @param outboundByReceipt 按入库实收明细分组的出库记录
     * @return 该供货来源允许减少及需保留的数量
     */
    private SaleChangeQuantitySource sourceQuantity(SaleChangeSupplyLine source, BigDecimal protectedDirect,
                                                    List<SaleChangeReceiptFact> sourceReceipts,
                                                    Map<Long, List<OutboundExecutionInventoryRespDto>> outboundByReceipt) {
        BigDecimal ordinaryOutbound = ZERO;
        BigDecimal retained = protectedDirect;
        BigDecimal releasable = ZERO;
        BigDecimal directRelease = ZERO;
        BigDecimal unpickedRelease = ZERO;
        for (SaleChangeReceiptFact receipt : sourceReceipts) {
            if (receipt.warehouseType() == 4) {
                continue;
            }
            BigDecimal shipped = outboundByReceipt.getOrDefault(receipt.receiptId(), List.of()).stream()
                    .map(row -> quantity(row.getOutboundQty())).reduce(ZERO, BigDecimal::add);
            ordinaryOutbound = ordinaryOutbound.add(shipped);
            retained = retained.add(receipt.ownershipQuantity());
            if (receipt.guardedQuantity().signum() == 0) {
                releasable = releasable.add(receipt.ownershipQuantity().subtract(shipped));
                directRelease = directRelease.add(receipt.ownershipQuantity()
                        .subtract(receipt.effectiveAllocationQuantity()));
                unpickedRelease = unpickedRelease.add(outboundByReceipt.getOrDefault(receipt.receiptId(), List.of())
                        .stream().map(row -> quantity(row.getUnpickedQty())).reduce(ZERO, BigDecimal::add));
            }
        }
        return new SaleChangeQuantitySource(source.productId(), source.saleQuantity(), retained,
                protectedDirect.add(ordinaryOutbound), releasable, directRelease, unpickedRelease);
    }

    /**
     * 按采购原行汇总已完成批次的直发保底，排除未实际发货的零数量明细。
     */
    private Map<Long, BigDecimal> directQuantities(SaleChangeSupplyFacts supply, List<SaleChangeReceiptFact> receipts) {
        Map<Long, BizFactoryInvoiceOrder> completed = supply.factories().stream()
                .filter(factory -> Objects.equals(factory.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .collect(Collectors.toMap(BizFactoryInvoiceOrder::getNoticeId, Function.identity()));
        Map<String, List<SaleChangeSupplyLine>> sources = supply.supplies().stream().filter(source -> source.stockUpType() == 1)
                .collect(Collectors.groupingBy(source -> source.orderId() + ":" + source.spuSnapshotId() + ":" + source.skuSnapshotId()));
        Map<String, Long> noticesByEntry = new HashMap<>();
        supply.entries().stream().filter(line -> JHLongUtil.isNotNullOrZero(line.noticeId())).forEach(line ->
                noticesByEntry.put(entryKey(line.entryType(), line.entryId()), line.noticeId()));
        Map<String, List<SaleChangeReceiptFact>> byFactorySource = receipts.stream().filter(row -> row.warehouseType() == 4)
                .collect(Collectors.groupingBy(row -> noticesByEntry.get(entryKey(row.entryType(), row.entryId())) + ":" + row.sourceProductId()));
        Map<Long, BigDecimal> result = new HashMap<>();
        Set<Long> coveredReceipts = new HashSet<>();
        for (BizFactoryInvoiceProduct product : supply.factoryProducts()) {
            BizFactoryInvoiceOrder factory = completed.get(product.getNoticeId());
            if (factory == null) {
                continue;
            }
            List<SaleChangeSupplyLine> matches = sources.getOrDefault(factory.getSourceOrderId() + ":" + product.getSpuSnapshotId()
                    + ":" + product.getSkuSnapshotId(), List.of());
            if (matches.size() != 1) {
                throw inconsistent(product.getReceiptProductId(), "工厂明细不能唯一关联采购原行");
            }
            SaleChangeSupplyLine source = matches.get(0);
            List<SaleChangeReceiptFact> batch = byFactorySource.getOrDefault(factory.getNoticeId() + ":" + source.productId(), List.of());
            BigDecimal expected = product.getExpectNum();
            // 同一工厂单可只发部分SKU，未发货的SKU也可能保留零数量明细。
            if (expected != null && expected.signum() == 0 && batch.isEmpty()) {
                continue;
            }
            BigDecimal received = ZERO;
            for (SaleChangeReceiptFact receipt : batch) {
                if (!coveredReceipts.add(receipt.receiptId())) {
                    throw inconsistent(product.getReceiptProductId(), "完成工厂明细重复覆盖同一实收");
                }
                received = received.add(receipt.receivedQuantity());
            }
            if (quantity(expected).signum() > 0 && batch.isEmpty()) {
                throw inconsistent(factory.getNoticeId(), "完成工厂入库尚未确认成功，请先恢复原入库任务");
            }
            result.merge(source.productId(), quantity(expected).max(received), BigDecimal::add);
        }
        if (receipts.stream().anyMatch(receipt -> receipt.warehouseType() == 4 && !coveredReceipts.contains(receipt.receiptId()))) {
            throw inconsistent("直发实收", "未能关联完成工厂批次");
        }
        return result;
    }

    /**
     * 库存备货在多张供货计划之间共用库存占用记录；各计划本批数量合计必须等于当前占用数量加未被冲销的出库数量。
     */
    private void validateInventoryBuckets(List<SaleChangeQuantityGroup> groups,
                                          List<InventoryCommitmentSummaryRespDto> commitments) {
        Map<String, BigDecimal> planned = new HashMap<>();
        groups.stream().filter(group -> group.stockUpType() == 0).forEach(group -> planned.merge(
                bucket(group.saleProductId(), group.skuPdId(), 0, 1), group.normalQuantity().add(group.giveawayQuantity()), BigDecimal::add));
        Map<String, InventoryCommitmentSummaryRespDto> summaries = commitments.stream().filter(row -> row.getStockUpType() == 0)
                .collect(Collectors.toMap(InventoryCommitmentSummaryRespDto::getRequestKey, Function.identity()));
        planned.forEach((key, quantity) -> {
            InventoryCommitmentSummaryRespDto row = summaries.get(key);
            if (row == null || row.getReservationQty() == null || row.getNetOutboundQty() == null
                    || row.getReservationQty().signum() < 0 || row.getNetOutboundQty().signum() < 0
                    || quantity.compareTo(row.getReservationQty().add(row.getNetOutboundQty())) != 0
                    || quantity.compareTo(row.getCurrentOccupiedQty()) != 0) {
                throw inconsistent(key, "库存备货计划合计与当前占用及净出库未核平");
            }
        });
    }

    private void validateOutbound(List<SaleChangeQuantityGroup> groups, List<OutboundExecutionInventoryRespDto> outbound) {
        Map<String, BigDecimal> planned = new HashMap<>();
        groups.forEach(group -> planned.merge(bucket(group.saleProductId(), group.skuPdId(), group.stockUpType(), 0),
                group.normalOutboundQuantity().add(group.giveawayOutboundQuantity()), BigDecimal::add));
        Map<String, BigDecimal> actual = new HashMap<>();
        Set<String> outboundIds = new HashSet<>();
        for (OutboundExecutionInventoryRespDto row : outbound) {
            BigDecimal shipped = quantity(row.getOutboundQty());
            if (shipped.signum() == 0) {
                continue;
            }
            if (row.getExecutionBill() == null || row.getOutboundOperationId() == null
                    || !JHLongUtil.isNotNullOrZero(row.getExecutionLineId())
                    || !outboundIds.add(row.getAllocationDetailId() + ":" + row.getOutboundOperationId() + ":"
                    + row.getExecutionBill().getExecutionBillType() + ":" + row.getExecutionBill().getExecutionBillId()
                    + ":" + row.getExecutionLineId())) {
                throw inconsistent(row.getAllocationDetailId(), "有效出库事实重复或缺少身份");
            }
            actual.merge(bucket(row.getSourceLineId(), row.getSkuPdId(), row.getStockUpType(), 0), shipped, BigDecimal::add);
        }
        Set<String> keys = new HashSet<>(planned.keySet());
        keys.addAll(actual.keySet());
        for (String key : keys) {
            if (planned.getOrDefault(key, ZERO).compareTo(actual.getOrDefault(key, ZERO)) != 0) {
                throw inconsistent(key, "ERP出库类别与WMS有效出库尚未核平，请先恢复原履约任务");
            }
        }
    }

    /**
     * 按销售产品行、SKU、备货方式和品级确定唯一的库存占用记录，多张供货计划共用这条记录的最终数量。
     *
     * @param saleLine 原销售行
     * @param sku SKU主数据
     * @param stockUp 备货方式
     * @param warehouse 品级：标品、赠品、次品等
     * @return 由销售产品、SKU、备货方式和品级组成的库存占用分组键
     */
    public static String bucket(Long saleLine, Long sku, Integer stockUp, Integer warehouse) {
        return saleLine + ":" + sku + ":" + stockUp + ":" + warehouse;
    }

    private ReservationBillProductInfoDto reservationProduct(Long id) {
        ReservationBillProductInfoDto product = new ReservationBillProductInfoDto();
        product.setReservationBillPdId(id);
        product.setLineKey(String.valueOf(id));
        return product;
    }

    private String entryKey(Integer type, Long id) {
        return type + ":" + id;
    }

    private BigDecimal quantity(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private ServiceException inconsistent(Object id, String reason) {
        ServiceException exception = new ServiceException(CommonErrorCode.OPERATION_ERROR);
        exception.initCause(new IllegalStateException("销售变更来源计算异常，id=" + id + "，reason=" + reason));
        return exception;
    }
}
