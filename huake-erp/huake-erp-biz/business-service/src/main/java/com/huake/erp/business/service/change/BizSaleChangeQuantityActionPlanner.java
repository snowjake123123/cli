package com.huake.erp.business.service.change;

import com.huake.erp.business.internal.model.SaleChangeQuantityActions;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.service.WmsPackingBaseService;
import com.huake.erp.wms.service.WmsPackingProductService;
import com.huake.erp.wms.api.dto.PickCancelReqDto;
import com.huake.erp.business.internal.model.SaleChangeQuantityExecution;
import com.huake.erp.business.internal.model.SaleChangeQuantityWrites;
import com.huake.erp.business.internal.model.SaleChangeQuantityFacts;
import com.huake.erp.business.internal.model.SaleChangeQuantityGroup;
import com.huake.erp.business.internal.model.SaleChangeQuantityPlan;
import com.huake.erp.business.internal.model.SaleChangeQuantitySource;
import com.huake.erp.business.internal.model.SaleChangeQuantityTarget;
import com.huake.erp.business.internal.model.SaleChangeReceiptFact;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.wms.api.dto.AllocationCancelItemDto;
import com.huake.erp.wms.api.dto.AllocationCancelReqDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillProductInfoDto;
import com.huake.erp.wms.api.dto.InventoryCommitmentSummaryRespDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillProductInfoDto;
import com.huake.erp.wms.api.dto.SalesCommitmentReleaseSourceDto;
import com.huake.erp.wms.api.dto.SalesInventoryCommitmentAdjustItemDto;
import com.huake.erp.wms.api.dto.SalesInventoryCommitmentAdjustReqDto;
import com.huake.erp.wms.service.InvoicePickingRevokePlanner;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryBatchQueryReqDto;
import com.huake.erp.common.tools.util.SecurityUtil;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 根据销售减量计算需撤销的普通拣货、需取消的分配明细，以及各入库实收明细需释放的销售占用数量。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class BizSaleChangeQuantityActionPlanner {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    @Resource
    private InvoicePickingRevokePlanner pickingPlanner;
    @Resource
    private WmsInvRemoteQueryService queryService;
    @Resource
    private WmsPackingBaseService packingService;
    @Resource
    private WmsPackingProductService packingProductService;

    /**
     * 一次算出全部库存操作请求；任一来源数量不足就拒绝整份方案，不能先执行其中一部分。
     *
     * @param sale 原销售订单类型和ID
     * @param facts 已核对的供货、实收、分配及出库数据
     * @param plan 各供货产品行和SKU行变更后的最终数量
     * @return 不含直发仓库（类型4）及出库冲销的WMS请求
     */
    public SaleChangeQuantityActions plan(ReservationBillInfoDto sale, SaleChangeQuantityFacts facts,
                                          SaleChangeQuantityPlan plan) {
        // 1. 将每个供货来源的减量对应到供货计划SKU，库存备货与采购、生产、委外备货分别处理。
        Map<Long, SaleChangeQuantityGroup> groupsBySource = new HashMap<>();
        Map<Long, SaleChangeQuantitySource> sources = new HashMap<>();
        facts.groups().forEach(group -> group.sources().forEach(source -> {
            groupsBySource.put(source.productId(), group);
            sources.put(source.productId(), source);
        }));
        Map<Long, List<SaleChangeReceiptFact>> receiptsBySource = facts.receipts().stream()
                .filter(row -> row.warehouseType() != 4 && row.guardedQuantity().signum() == 0)
                .sorted(Comparator.comparing(SaleChangeReceiptFact::receiptId))
                .collect(Collectors.groupingBy(SaleChangeReceiptFact::sourceProductId, LinkedHashMap::new, Collectors.toList()));
        Map<Long, List<List<OutboundExecutionInventoryRespDto>>> allocationsByReceipt = allocationStages(facts.outbound()).values().stream()
                .filter(rows -> rows.get(0).getInboundReceiptDetailId() != null)
                .collect(Collectors.groupingBy(rows -> rows.get(0).getInboundReceiptDetailId()));
        Map<Long, BigDecimal> releases = new LinkedHashMap<>();
        Map<Long, BigDecimal> cancellations = new LinkedHashMap<>();
        Map<String, BigDecimal> reductions = new LinkedHashMap<>();
        for (SaleChangeQuantityTarget target : plan.sources()) {
            SaleChangeQuantityGroup group = groupsBySource.get(target.id());
            SaleChangeQuantitySource source = sources.get(target.id());
            BigDecimal release = source.retainedQuantity().subtract(target.secondQuantity());
            if (group.stockUpType() == 0) {
                String key = bucket(group, 1);
                reductions.merge(key, source.saleQuantity().subtract(target.firstQuantity()), BigDecimal::add);
            } else if (release.signum() > 0) {
                chooseReceipts(target.id(), release, receiptsBySource.getOrDefault(target.id(), List.of()),
                        allocationsByReceipt, releases, cancellations);
            }
        }
        // 2. 采购、生产和委外按指定入库实收明细释放占用并取消分配；库存备货只减少本次占用，保留已出库数量。
        Map<Long, SaleChangeReceiptFact> receipts = facts.receipts().stream()
                .collect(Collectors.toMap(SaleChangeReceiptFact::receiptId, Function.identity()));
        releases.forEach((id, amount) -> reductions.merge(bucket(groupsBySource.get(receipts.get(id).sourceProductId()),
                receipts.get(id).warehouseType()), amount, BigDecimal::add));
        Map<String, InventoryCommitmentSummaryRespDto> summaries = facts.commitments().stream()
                .collect(Collectors.toMap(InventoryCommitmentSummaryRespDto::getRequestKey, Function.identity()));
        reductions.forEach((key, amount) -> {
            InventoryCommitmentSummaryRespDto summary = summaries.get(key);
            if (summary == null || amount.signum() < 0 || amount.compareTo(summary.getCurrentOccupiedQty()) > 0) {
                throw inconsistent(key, "本次释放超过原承诺");
            }
            if (summary.getStockUpType() == 0) {
                chooseInventoryAllocations(key, amount, summary, facts.outbound(), cancellations);
            }
        });
        // 3. 按原拣货记录确定撤拣顺序，按原分配明细ID取消分配；只提交数量有变化的普通库存占用记录。
        List<AllocationCancelReqDto> allocations = allocationRequests(sale, facts.outbound(), cancellations);
        SalesInventoryCommitmentAdjustReqDto commitment = commitmentRequest(
                sale, facts, reductions, releases, summaries, groupsBySource);
        log.info("销售减量需取消的分配数量及各入库实收明细释放量已确定，receiptCount={}，allocationCount={}，bucketCount={}",
                releases.size(), cancellations.size(), reductions.size());
        return new SaleChangeQuantityActions(pickingPlanner.buildDelta(facts.outbound(), cancellations, ignored -> sale),
                allocations, commitment);
    }

    /**
     * 删除重建普通出运计划单时，取消其全部未出库分配；释放的销售库存占用和成本仍仅限合同减少数量。
     *
     * @param execution 原销售减量执行方案
     * @param writes 已确定的待重建普通出运计划单范围
     * @return 按原记录计算的撤拣、取消分配和销售占用调整请求
     */
    public SaleChangeQuantityActions prepareInvoiceRebuild(SaleChangeQuantityExecution execution, SaleChangeQuantityWrites writes) {
        List<Long> ids = writes.shipment().invoiceRebuilds();
        if (ids.isEmpty()) {
            return execution.actions();
        }
        // 1. 查询待删除出运计划单的全部产品，不漏掉本次未修改SKU的分配记录。
        OutboundExecutionInventoryBatchQueryReqDto request = new OutboundExecutionInventoryBatchQueryReqDto();
        request.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
        BusinessBillInfoDto source = new BusinessBillInfoDto();
        source.setBusinessBillType(execution.sale().getReservationBillType());
        source.setBusinessBillId(execution.sale().getReservationBillId());
        source.setBusinessBillCode(execution.sale().getReservationBillCode());
        source.setBusinessBillCreatorId(execution.sale().getReservationBillCreatorId());
        request.setSourceBill(source);
        request.setIncludeClosed(Boolean.TRUE);
        List<OutboundExecutionInventoryRespDto> facts = queryService.outboundExecutionInventoryBatchQuery(request);
        Map<Long, BigDecimal> cancellations = new LinkedHashMap<>();
        execution.actions().allocations().forEach(row -> row.getCancelItems().forEach(item ->
                cancellations.merge(item.getAllocationDetailId(), item.getCancelQuantity(), BigDecimal::add)));
        Map<Long, BigDecimal> rebuilt = new LinkedHashMap<>();
        for (OutboundExecutionInventoryRespDto fact : facts) {
            if (fact.getAllocationExecutionBill() == null || !ids.contains(fact.getAllocationExecutionBill().getExecutionBillId())) {
                continue;
            }
            if (Objects.equals(fact.getWarehouseType(), 4) || quantity(fact.getOutboundQty()).signum() > 0) {
                throw inconsistent(fact.getAllocationDetailId(), "待重建出运仍有直发或有效出库");
            }
            BigDecimal pending = quantity(fact.getUnpickedQty()).add(quantity(fact.getPickedPendingQty()));
            if (pending.signum() > 0) {
                rebuilt.merge(fact.getAllocationDetailId(), pending, BigDecimal::add);
            }
        }
        cancellations.putAll(rebuilt);
        // 2. 调用原撤拣计算方法，撤销本批全部未出库拣货；保留同时含普通发货和直发的出运计划单。
        log.info("待重建普通出运计划单需取消的未出库分配数量已确定，saleId={}，invoiceIds={}，allocationCount={}",
                execution.sale().getReservationBillId(), ids, rebuilt.size());
        List<PickCancelReqDto> picks = pickingPlanner.buildDelta(facts, cancellations, ignored -> execution.sale());
        verifyRebuiltPackingQuantities(ids, picks);
        return new SaleChangeQuantityActions(picks, allocationRequests(execution.sale(), facts, cancellations), execution.actions().commitment());
    }

    /**
     * 删除已打包的旧出运及下游单据前，核对整张拣配单的待发数量与需撤销拣货数量；WMS少返回记录时不能继续删除。
     */
    private void verifyRebuiltPackingQuantities(List<Long> invoiceIds, List<PickCancelReqDto> picks) {
        List<WmsPackingBase> packings = packingService.list(new LambdaQueryWrapper<WmsPackingBase>()
                .in(WmsPackingBase::getSourceOrderId, invoiceIds)
                .ne(WmsPackingBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        if (packings.isEmpty()) {
            return;
        }
        Map<Long, BigDecimal> sends = packingProductService.list(new LambdaQueryWrapper<WmsPackingProduct>()
                .in(WmsPackingProduct::getPackingId, packings.stream().map(WmsPackingBase::getPackingId).toList())).stream()
                .collect(Collectors.toMap(WmsPackingProduct::getPackingId, row -> quantity(row.getSendNum()), BigDecimal::add));
        Map<Long, BigDecimal> cancellations = picks.stream().collect(Collectors.toMap(row -> row.getExecutionBill().getExecutionBillId(),
                row -> row.getCancelItems().stream().map(item -> item.getCancelQuantity()).reduce(ZERO, BigDecimal::add), BigDecimal::add));
        for (WmsPackingBase packing : packings) {
            BigDecimal expected = Objects.equals(packing.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())
                    ? sends.getOrDefault(packing.getPackingId(), ZERO) : ZERO;
            if (expected.compareTo(cancellations.getOrDefault(packing.getPackingId(), ZERO)) != 0) {
                throw inconsistent(packing.getPackingId(), "待清理JP的未出库打包量与WMS原拣货未核平");
            }
        }
    }

    private void chooseReceipts(Long sourceId, BigDecimal remaining, List<SaleChangeReceiptFact> receipts,
                                Map<Long, List<List<OutboundExecutionInventoryRespDto>>> allocations,
                                Map<Long, BigDecimal> releases, Map<Long, BigDecimal> cancellations) {
        for (int stage = 0; stage < 3 && remaining.signum() > 0; stage++) {
            for (SaleChangeReceiptFact receipt : receipts) {
                if (stage == 0) {
                    BigDecimal release = remaining.min(receipt.ownershipQuantity().subtract(receipt.effectiveAllocationQuantity()));
                    releases.merge(receipt.receiptId(), release, BigDecimal::add);
                    remaining = remaining.subtract(release);
                } else {
                    boolean unpicked = stage == 1;
                    for (List<OutboundExecutionInventoryRespDto> rows : allocations.getOrDefault(receipt.receiptId(), List.of())) {
                        OutboundExecutionInventoryRespDto allocation = rows.get(0);
                        BigDecimal capacity = rows.stream().map(row -> quantity(stageValue(row, unpicked)))
                                .reduce(ZERO, BigDecimal::add);
                        BigDecimal cancel = remaining.min(capacity);
                        releases.merge(receipt.receiptId(), cancel, BigDecimal::add);
                        cancellations.merge(allocation.getAllocationDetailId(), cancel, BigDecimal::add);
                        remaining = remaining.subtract(cancel);
                    }
                }
            }
        }
        releases.entrySet().removeIf(entry -> entry.getValue().signum() == 0);
        cancellations.entrySet().removeIf(entry -> entry.getValue().signum() == 0);
        if (remaining.signum() != 0) {
            throw inconsistent(sourceId, "普通实收的当前阶段容量不足");
        }
    }

    private BigDecimal stageValue(OutboundExecutionInventoryRespDto row, boolean unpicked) {
        return unpicked ? row.getUnpickedQty() : row.getPickedPendingQty();
    }

    private void chooseInventoryAllocations(String key, BigDecimal reduction, InventoryCommitmentSummaryRespDto summary,
                                            List<OutboundExecutionInventoryRespDto> outbound,
                                            Map<Long, BigDecimal> cancellations) {
        List<OutboundExecutionInventoryRespDto> rows = outbound.stream()
                .filter(row -> Objects.equals(key, bucket(row))).toList();
        BigDecimal pending = rows.stream().map(row -> quantity(row.getUnpickedQty()).add(quantity(row.getPickedPendingQty())))
                .reduce(ZERO, BigDecimal::add);
        BigDecimal unallocated = summary.getReservationQty().subtract(pending);
        if (unallocated.signum() < 0) {
            throw inconsistent(key, "库存占用与分配未核平");
        }
        BigDecimal remaining = reduction.subtract(unallocated).max(ZERO);
        Map<Long, List<OutboundExecutionInventoryRespDto>> allocations = allocationStages(rows);
        for (boolean unpicked : List.of(true, false)) {
            for (Map.Entry<Long, List<OutboundExecutionInventoryRespDto>> entry : allocations.entrySet()) {
                BigDecimal capacity = entry.getValue().stream().map(row -> quantity(stageValue(row, unpicked)))
                        .reduce(ZERO, BigDecimal::add);
                BigDecimal cancel = remaining.min(capacity);
                if (cancel.signum() > 0) {
                    cancellations.merge(entry.getKey(), cancel, BigDecimal::add);
                    remaining = remaining.subtract(cancel);
                }
            }
        }
        if (remaining.signum() != 0) {
            throw inconsistent(key, "库存未出库分配不足");
        }
    }

    private Map<Long, List<OutboundExecutionInventoryRespDto>> allocationStages(List<OutboundExecutionInventoryRespDto> facts) {
        return facts.stream().filter(row -> row.getWarehouseType() != 4)
                .sorted(Comparator.comparing(OutboundExecutionInventoryRespDto::getAllocationDetailId))
                .collect(Collectors.groupingBy(OutboundExecutionInventoryRespDto::getAllocationDetailId,
                        LinkedHashMap::new, Collectors.toList()));
    }

    private List<AllocationCancelReqDto> allocationRequests(ReservationBillInfoDto sale,
                                                           List<OutboundExecutionInventoryRespDto> facts,
                                                           Map<Long, BigDecimal> cancellations) {
        Map<Long, List<OutboundExecutionInventoryRespDto>> allocations = allocationStages(facts);
        Map<String, AllocationCancelReqDto> requests = new LinkedHashMap<>();
        cancellations.forEach((id, quantity) -> {
            OutboundExecutionInventoryRespDto fact = allocations.get(id).get(0);
            ExecutionBillInfoDto execution = fact.getAllocationExecutionBill();
            if (execution == null || fact.getAllocationExecutionLineId() == null || fact.getWarehouseType() == 4) {
                throw inconsistent(id, "原分配执行身份缺失");
            }
            String key = execution.getExecutionBillType() + ":" + execution.getExecutionBillId();
            AllocationCancelReqDto request = requests.computeIfAbsent(key, ignored -> {
                AllocationCancelReqDto data = new AllocationCancelReqDto();
                data.setReservationBill(sale);
                data.setExecutionBill(execution);
                data.setCancelReasonCode(1);
                data.setCancelItems(new ArrayList<>());
                return data;
            });
            AllocationCancelItemDto item = new AllocationCancelItemDto();
            item.setAllocationDetailId(id);
            item.setReservationBillProduct(reservationProduct(fact.getSourceLineId(), String.valueOf(id)));
            ExecutionBillProductInfoDto line = new ExecutionBillProductInfoDto();
            line.setExecutionBillPdId(fact.getAllocationExecutionLineId());
            line.setLineKey(String.valueOf(id));
            item.setExecutionBillProduct(line);
            item.setPdId(fact.getPdId());
            item.setSkuPdId(fact.getSkuPdId());
            item.setWarehouseType(fact.getWarehouseType());
            item.setStockUpType(fact.getStockUpType());
            item.setCancelQuantity(quantity);
            request.getCancelItems().add(item);
        });
        return new ArrayList<>(requests.values());
    }

    private SalesInventoryCommitmentAdjustReqDto commitmentRequest(ReservationBillInfoDto sale, SaleChangeQuantityFacts facts,
                                                                   Map<String, BigDecimal> reductions,
                                                                   Map<Long, BigDecimal> releases,
                                                                   Map<String, InventoryCommitmentSummaryRespDto> summaries,
                                                                   Map<Long, SaleChangeQuantityGroup> groupsBySource) {
        if (reductions.isEmpty()) {
            return null;
        }
        Map<String, SaleChangeQuantityGroup> groupByBucket = new HashMap<>();
        facts.groups().forEach(group -> List.of(1, 2, 3).forEach(type -> groupByBucket.putIfAbsent(bucket(group, type), group)));
        Map<Long, SaleChangeReceiptFact> receipts = facts.receipts().stream()
                .collect(Collectors.toMap(SaleChangeReceiptFact::receiptId, Function.identity()));
        Map<Long, Long> productsBySku = new HashMap<>();
        facts.supply().products().forEach(product -> product.getSkuList().forEach(sku ->
                productsBySku.put(sku.getProductSkuId(), product.getPdId())));
        Map<String, List<SalesCommitmentReleaseSourceDto>> sourcesByBucket = new HashMap<>();
        releases.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(release -> {
            SaleChangeReceiptFact receipt = receipts.get(release.getKey());
            String key = bucket(groupsBySource.get(receipt.sourceProductId()), receipt.warehouseType());
            SalesCommitmentReleaseSourceDto source = new SalesCommitmentReleaseSourceDto();
            source.setInboundReceiptDetailId(receipt.receiptId());
            source.setReleaseQuantity(release.getValue());
            sourcesByBucket.computeIfAbsent(key, ignored -> new ArrayList<>()).add(source);
        });
        SalesInventoryCommitmentAdjustReqDto request = new SalesInventoryCommitmentAdjustReqDto();
        request.setReservationBill(sale);
        request.setReasonCode(1);
        List<SalesInventoryCommitmentAdjustItemDto> items = new ArrayList<>();
        reductions.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            SaleChangeQuantityGroup group = groupByBucket.get(entry.getKey());
            InventoryCommitmentSummaryRespDto summary = summaries.get(entry.getKey());
            Long pdId = productsBySku.get(group.productSkuId());
            if (pdId == null) {
                throw inconsistent(group.productSkuId(), "计划原行缺失");
            }
            SalesInventoryCommitmentAdjustItemDto item = new SalesInventoryCommitmentAdjustItemDto();
            item.setReservationBillProduct(reservationProduct(group.saleProductId(), entry.getKey()));
            item.setPdId(pdId);
            item.setSkuPdId(group.skuPdId());
            item.setStockUpType(group.stockUpType());
            item.setWarehouseType(summary.getWarehouseType());
            item.setTargetTotalQuantity(summary.getCurrentOccupiedQty().subtract(entry.getValue()));
            item.setReleaseSources(sourcesByBucket.getOrDefault(entry.getKey(), List.of()));
            items.add(item);
        });
        request.setItems(items);
        return request;
    }

    private ReservationBillProductInfoDto reservationProduct(Long id, String key) {
        ReservationBillProductInfoDto product = new ReservationBillProductInfoDto();
        product.setReservationBillPdId(id);
        product.setLineKey(key);
        return product;
    }

    private String bucket(SaleChangeQuantityGroup group, Integer warehouse) {
        return BizSaleChangeInventoryFactService.bucket(group.saleProductId(), group.skuPdId(), group.stockUpType(), warehouse);
    }

    private String bucket(OutboundExecutionInventoryRespDto row) {
        return BizSaleChangeInventoryFactService.bucket(row.getSourceLineId(), row.getSkuPdId(), row.getStockUpType(), row.getWarehouseType());
    }

    private BigDecimal quantity(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private ServiceException inconsistent(Object id, String reason) {
        ServiceException exception = new ServiceException(CommonErrorCode.OPERATION_ERROR);
        exception.initCause(new IllegalStateException("销售变更处理异常，id=" + id + "，reason=" + reason));
        return exception;
    }
}
