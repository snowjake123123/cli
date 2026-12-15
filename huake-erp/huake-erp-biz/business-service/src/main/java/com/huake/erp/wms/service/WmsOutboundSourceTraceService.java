package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizAfterSalesOrderProductSku;
import com.huake.erp.business.entity.BizAfterSalesOrderProductSpu;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizAfterSalesOrderProductSkuService;
import com.huake.erp.business.service.BizAfterSalesOrderProductSpuService;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.pm.dao.PmOutsourcingEntryMapper;
import com.huake.erp.pm.dao.PmOutsourcingEntryProductMapper;
import com.huake.erp.pm.dao.PmProductionEntryMapper;
import com.huake.erp.pm.dao.PmProductionEntryProductMapper;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingEntryProduct;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.entity.PmProductionEntryProduct;
import com.huake.erp.system.util.DecimalFormatUtil;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.InboundBillInfoDto;
import com.huake.erp.wms.api.dto.InboundBillProductInfoDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.api.dto.PickingOriginRespDto;
import com.huake.erp.wms.dao.WmsEntryBaseMapper;
import com.huake.erp.wms.dao.WmsEntryProductMapper;
import com.huake.erp.wms.dao.WmsInvoiceBaseMapper;
import com.huake.erp.wms.dao.WmsOtherInOrderMapper;
import com.huake.erp.wms.dao.WmsOtherInProductMapper;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsOtherInOrder;
import com.huake.erp.wms.entity.WmsOtherInProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.enums.WmsOutboundStatusEnum;
import com.huake.erp.wms.internal.model.OutboundExecutionDisplayResult;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.vo.req.WmsOutboundSaleSupplyInfoVo;
import com.huake.erp.wms.vo.resp.WmsOutboundProductSkuInfoVo;
import com.huake.erp.wms.vo.resp.WmsOutboundProductVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 销售出库产品的 WMS 物理来源追溯。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Slf4j
@Service
public class WmsOutboundSourceTraceService {

    private static final String NORMAL = "NORMAL";
    private static final String EMPTY = "EMPTY";
    private static final String QUERY_FAILED = "QUERY_FAILED";
    private static final String DATA_INCOMPLETE = "DATA_INCOMPLETE";
    private static final String OPENING_SOURCE_CODE = "期初库存";
    private static final String HISTORICAL_RETURN_SOURCE_CODE = "历史退货库存";
    private static final int GIFT_WAREHOUSE_TYPE = 2;
    private static final int FACTORY_DIRECT_WAREHOUSE_TYPE = 4;
    private static final long AMBIGUOUS_LINE_ID = -1L;

    @Resource
    private WmsInvRemoteQueryService remoteQueryService;
    @Resource
    private WmsOutboundDeliveryProductService outboundProductService;
    @Resource
    private WmsPackingBaseService packingBaseService;
    @Resource
    private WmsInvoiceBaseMapper invoiceBaseMapper;
    @Resource
    private WmsInvoiceProductService invoiceProductService;
    @Resource
    private BizAfterSalesOrderService bizAfterSalesOrderService;
    @Resource
    private BizDomesticOrderProductService domesticOrderProductService;
    @Resource
    private BizExportOrderProductService exportOrderProductService;
    @Resource
    private BizAfterSalesOrderProductSpuService afterSalesOrderProductSpuService;
    @Resource
    private BizAfterSalesOrderProductSkuService afterSalesOrderProductSkuService;
    @Resource
    private WmsEntryBaseMapper entryBaseMapper;
    @Resource
    private WmsEntryProductMapper entryProductMapper;
    @Resource
    private PmProductionEntryMapper productionEntryMapper;
    @Resource
    private PmProductionEntryProductMapper productionEntryProductMapper;
    @Resource
    private PmOutsourcingEntryMapper outsourcingEntryMapper;
    @Resource
    private PmOutsourcingEntryProductMapper outsourcingEntryProductMapper;
    @Resource
    private WmsOtherInOrderMapper otherInOrderMapper;
    @Resource
    private WmsOtherInProductMapper otherProductMapper;
    @Resource
    private BizProductSkuSnapshotService productSkuSnapshotService;

    /**
     * 查询并回填每个 SKU 的标准入库来源。
     *
     * @param delivery 出库单
     * @param products 出库产品
     * @return 同次 WMS 查询形成的仓库展示结果
     */
    public OutboundExecutionDisplayResult fillSourceTrace(WmsOutboundDeliveryBase delivery,
                                                          List<WmsOutboundProductVo> products) {
        return fillSourceTrace(delivery, products, null);
    }

    /**
     * 查询并回填每个 SKU 的标准入库来源（复用调用方已加载数据）。
     *
     * @param delivery    出库单
     * @param products    出库产品
     * @param productRows 出库单产品实体行（为 null 时内部查询）
     * @return 同次 WMS 查询形成的仓库展示结果
     */
    public OutboundExecutionDisplayResult fillSourceTrace(WmsOutboundDeliveryBase delivery,
                                                          List<WmsOutboundProductVo> products,
                                                          List<WmsOutboundDeliveryProduct> productRows) {
        if (delivery == null || CollUtil.isEmpty(products)) {
            return OutboundExecutionDisplayResult.empty();
        }
        List<String> displayErrors = new ArrayList<>();
        Map<Long, WmsOutboundProductVo> productVoById = products.stream()
                .filter(product -> product.getOutboundDeliveryProductId() != null)
                .collect(Collectors.toMap(WmsOutboundProductVo::getOutboundDeliveryProductId,
                        Function.identity(), (left, right) -> left));
        // 详情链路已加载产品实体行时直接复用，避免同请求重复查询
        List<WmsOutboundDeliveryProduct> rows = productRows == null
                ? outboundProductService.listByBillId(delivery.getBillId()) : productRows;
        Map<TraceLineKey, TraceTarget> targets = buildTargets(delivery, rows, productVoById, displayErrors);
        if (targets.isEmpty()) {
            displayErrors.add("outbound product source mapping is empty");
            return displayResult(Collections.emptyMap(), displayErrors);
        }
        ExecutionBillInfoDto executionBill = executionBill(delivery);
        if (executionBill == null) {
            targets.values().forEach(target -> mark(target.sku(), DATA_INCOMPLETE,
                    "unsupported outbound execution bill"));
            displayErrors.add("unsupported outbound execution bill");
            return displayResult(emptyWarehouseNames(targets), displayErrors);
        }

        List<OutboundExecutionInventoryRespDto> facts = new ArrayList<>();
        Map<SourceOrderKey, List<TraceTarget>> targetsBySource = targets.values().stream()
                .filter(TraceTarget::queryable)
                .collect(Collectors.groupingBy(TraceTarget::querySource, LinkedHashMap::new, Collectors.toList()));
        List<SourceOrderKey> querySources = queryableSources(targetsBySource, displayErrors);
        try {
            facts.addAll(queryFacts(delivery, executionBill, querySources,
                    targets.values().stream().filter(TraceTarget::queryable).toList()));
        } catch (RuntimeException exception) {
            log.warn("查询销售出库产品来源失败，outboundId={}，sourceCount={}",
                    delivery.getBillId(), querySources.size(), exception);
            displayErrors.add("WMS outbound execution query failed");
            targets.values().stream().filter(TraceTarget::queryable).forEach(target -> {
                mark(target.sku(), QUERY_FAILED, exception.getMessage());
                target.sku().setSupplyInfos(Collections.emptyList());
            });
        }
        applyFacts(delivery, targets, facts);
        Map<String, List<String>> warehouses = warehouseNames(delivery, targets, facts, displayErrors);
        fillPickingSourceTrace(delivery, rows, productVoById, warehouses);
        return displayResult(warehouses, displayErrors);
    }

    /**
     * 正常拣配链各状态统一展示本JP原拣货来源；历史来源不完整时保留原有适配结果。
     *
     * @param delivery   出库单
     * @param rows       出库产品实体行
     * @param products   出库产品视图
     * @param warehouses 同次请求的仓库展示结果
     */
    private void fillPickingSourceTrace(WmsOutboundDeliveryBase delivery, List<WmsOutboundDeliveryProduct> rows,
                                        Map<Long, WmsOutboundProductVo> products, Map<String, List<String>> warehouses) {
        if (!Objects.equals(delivery.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                || Objects.equals(delivery.getBillStatus(), WmsOutboundStatusEnum.CANCELLED.getValue())) {
            return;
        }
        try {
            WmsPackingBase packing = packingBaseService.getById(delivery.getSourceBillId());
            if (packing == null) {
                return;
            }
            ExecutionBillInfoDto execution = executionBill(BizSourceBillTypeEnum.PACKING_SHEET.getValue(),
                    packing.getPackingId(), packing.getBillCode(), packing.getPreparedBy());
            if (execution == null) {
                return;
            }
            Map<TraceLineKey, TraceTarget> targets = buildTargets(delivery, rows, products, new ArrayList<>(), true);
            List<TraceTarget> queryTargets = targets.values().stream().filter(TraceTarget::queryable)
                    .filter(target -> target.querySource().code() != null && target.querySource().creatorId() != null).toList();
            List<SourceOrderKey> sources = queryTargets.stream().map(TraceTarget::querySource).distinct().toList();
            Map<TraceLineKey, List<OutboundExecutionInventoryRespDto>> factsByLine = queryFacts(
                    delivery, execution, sources, queryTargets, true).stream()
                    .filter(fact -> fact != null && fact.getSourceBill() != null)
                    .collect(Collectors.groupingBy(fact -> new TraceLineKey(fact.getSourceBill().getBusinessBillType(),
                            fact.getSourceBill().getBusinessBillId(), fact.getSourceLineId(), fact.getExecutionLineId(),
                            fact.getPdId(), fact.getSkuPdId())));
            Map<TraceLineKey, TraceTarget> pickingTargets = new LinkedHashMap<>();
            List<OutboundExecutionInventoryRespDto> pickingFacts = new ArrayList<>();
            for (TraceTarget target : queryTargets) {
                List<OutboundExecutionInventoryRespDto> scoped = pickingSourceFacts(
                        matchingFacts(target, factsByLine), packing.getPackingId());
                BigDecimal picked = scoped.stream().map(OutboundExecutionInventoryRespDto::getEffectiveAllocationQty)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                // 只有原拣货证据完整且覆盖本SKU发货量时才替换，避免历史异常或分批出库误套整JP来源。
                if (target.sku().getSendNum() != null && picked.signum() > 0
                        && picked.compareTo(target.sku().getSendNum()) == 0) {
                    pickingTargets.put(target.key(), target);
                    pickingFacts.addAll(scoped);
                }
            }
            if (!pickingTargets.isEmpty()) {
                // applyFacts按原有状态选择数量，两种数量均为本JP原拣货量，不随出库消费变化。
                // 清除旧查询诊断，使完整原拣货也能修复历史出库查询为空/异常的展示。
                pickingTargets.values().forEach(target -> mark(target.sku(), null, null));
                applyFacts(delivery, pickingTargets, pickingFacts);
                warehouses.putAll(warehouseNames(delivery, pickingTargets, pickingFacts, new ArrayList<>()));
            }
        } catch (RuntimeException exception) {
            log.warn("本JP拣货溯源查询异常，保留既有历史来源适配结果，outboundId={}，packingId={}",
                    delivery.getBillId(), delivery.getSourceBillId(), exception);
        }
    }

    /**
     * 按本JP尚未撤销的原拣货量形成展示副本，已出库消费不扣减拣货来源。
     * 缺少原片或阶段预算不一致时不猜测来源，交回既有历史适配。
     */
    private List<OutboundExecutionInventoryRespDto> pickingSourceFacts(
            List<OutboundExecutionInventoryRespDto> facts, Long packingId) {
        List<OutboundExecutionInventoryRespDto> result = new ArrayList<>();
        Set<Long> seenOrigins = new HashSet<>();
        for (OutboundExecutionInventoryRespDto fact : facts) {
            BigDecimal picked = positive(fact.getPickedPendingQty()).add(positive(fact.getOutboundQty()));
            if (picked.signum() == 0) {
                continue;
            }
            List<PickingOriginRespDto> origins = fact.getPickingOrigins();
            if (!JHLongUtil.isNotNullOrZero(fact.getAllocationDetailId()) || CollUtil.isEmpty(origins)
                    || origins.stream().anyMatch(origin -> origin == null
                    || !JHLongUtil.isNotNullOrZero(origin.getOriginalPickingRecordId())
                    || !seenOrigins.add(origin.getOriginalPickingRecordId())
                    || !Objects.equals(origin.getAllocationDetailId(), fact.getAllocationDetailId())
                    || origin.getExecutionBill() == null || origin.getRemainingQuantity() == null
                    || origin.getRemainingQuantity().signum() < 0)
                    || origins.stream().map(PickingOriginRespDto::getRemainingQuantity)
                    .reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(picked) != 0) {
                return List.of();
            }
            BigDecimal quantity = origins.stream().filter(origin -> Objects.equals(
                            origin.getExecutionBill().getExecutionBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                            && Objects.equals(origin.getExecutionBill().getExecutionBillId(), packingId))
                    .map(PickingOriginRespDto::getRemainingQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (quantity.signum() > 0) {
                OutboundExecutionInventoryRespDto copy = new OutboundExecutionInventoryRespDto();
                BeanUtils.copyProperties(fact, copy);
                copy.setEffectiveAllocationQty(quantity);
                copy.setOutboundQty(quantity);
                result.add(copy);
            }
        }
        return result;
    }

    private List<SourceOrderKey> queryableSources(Map<SourceOrderKey, List<TraceTarget>> targetsBySource,
                                                  List<String> displayErrors) {
        List<SourceOrderKey> sources = new ArrayList<>();
        targetsBySource.forEach((source, sourceTargets) -> {
            if (source.type() == null || source.id() == null || source.code() == null || source.creatorId() == null) {
                displayErrors.add("source bill snapshot incomplete: " + source.type() + ":" + source.id());
                sourceTargets.forEach(target -> {
                    mark(target.sku(), DATA_INCOMPLETE, "source bill snapshot incomplete");
                    target.sku().setSupplyInfos(Collections.emptyList());
                });
                return;
            }
            sources.add(source);
        });
        return sources;
    }

    private BusinessBillInfoDto sourceBill(SourceOrderKey source) {
        BusinessBillInfoDto sourceBill = new BusinessBillInfoDto();
        sourceBill.setBusinessBillType(source.type());
        sourceBill.setBusinessBillId(source.id());
        sourceBill.setBusinessBillCode(source.code());
        sourceBill.setBusinessBillCreatorId(source.creatorId());
        return sourceBill;
    }

    private Map<String, List<String>> emptyWarehouseNames(Map<TraceLineKey, TraceTarget> targets) {
        Map<String, List<String>> result = new LinkedHashMap<>();
        targets.values().forEach(target -> result.put(productSkuKey(target), List.of()));
        return result;
    }

    private Map<String, List<String>> warehouseNames(WmsOutboundDeliveryBase delivery,
                                                     Map<TraceLineKey, TraceTarget> targets,
                                                     List<OutboundExecutionInventoryRespDto> facts,
                                                     List<String> displayErrors) {
        Map<TraceLineKey, List<OutboundExecutionInventoryRespDto>> factsByLine = facts.stream()
                .filter(Objects::nonNull)
                .filter(fact -> fact.getSourceBill() != null)
                .collect(Collectors.groupingBy(fact -> new TraceLineKey(fact.getSourceBill().getBusinessBillType(),
                        fact.getSourceBill().getBusinessBillId(), fact.getSourceLineId(), fact.getExecutionLineId(),
                        fact.getPdId(), fact.getSkuPdId())));
        Map<String, List<String>> result = emptyWarehouseNames(targets);
        boolean completed = physicalFactsDisplayed(delivery.getBillStatus());
        for (TraceTarget target : targets.values()) {
            Map<Long, String> warehouses = new LinkedHashMap<>();
            matchingFacts(target, factsByLine).stream()
                    .filter(fact -> displayQuantity(completed, fact).signum() > 0)
                    .filter(fact -> expectedWarehouseType(delivery, fact.getWarehouseType()))
                    .sorted(Comparator.comparing(OutboundExecutionInventoryRespDto::getWarehouseId,
                            Comparator.nullsLast(Long::compareTo)))
                    .forEach(fact -> collectWarehouse(target, fact, warehouses, displayErrors));
            result.put(productSkuKey(target), List.copyOf(warehouses.values()));
        }
        return result;
    }

    private BigDecimal displayQuantity(boolean completed, OutboundExecutionInventoryRespDto fact) {
        return completed ? positive(fact.getOutboundQty()) : positive(fact.getEffectiveAllocationQty());
    }

    /**
     * 判断出库单是否按物理出库事实展示溯源：已出库（全部出库）与已作废（作废前已发生的出库
     * 照样可溯源）都以 outbound_inventory_detail 物理事实为准并锚定出库单产品行；
     * 未出库按有效分配展示。
     *
     * @param billStatus 出库单状态
     * @return 按物理出库事实展示时返回 true
     */
    private boolean physicalFactsDisplayed(Integer billStatus) {
        return Objects.equals(billStatus, WmsOutboundStatusEnum.ALL_OUTBOUND.getValue())
                || Objects.equals(billStatus, WmsOutboundStatusEnum.CANCELLED.getValue());
    }

    /**
     * 有效单据按实际货源仓别展示，历史拣配履约也可能从直发仓扣库存。
     *
     * @param billStatus 单据状态
     * @return 未完成、执行中或已完成时为 true
     */
    private boolean actualWarehouseFactsDisplayed(Integer billStatus) {
        return Objects.equals(billStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                || Objects.equals(billStatus, BizOrderStatusEnum.EXECUTE.getValue())
                || Objects.equals(billStatus, BizOrderStatusEnum.COMPLETED.getValue());
    }

    private boolean expectedWarehouseType(WmsOutboundDeliveryBase delivery, Integer warehouseType) {
        if (actualWarehouseFactsDisplayed(delivery.getBillStatus())) {
            return true;
        }
        if (Boolean.TRUE.equals(delivery.getIsFactoryDirect())) {
            return Objects.equals(warehouseType, FACTORY_DIRECT_WAREHOUSE_TYPE);
        }
        return Objects.equals(warehouseType, 1) || Objects.equals(warehouseType, GIFT_WAREHOUSE_TYPE)
                || Objects.equals(warehouseType, 3);
    }

    private void collectWarehouse(TraceTarget target,
                                  OutboundExecutionInventoryRespDto fact,
                                  Map<Long, String> warehouses,
                                  List<String> displayErrors) {
        if (fact.getWarehouseId() == null || fact.getWarehouseName() == null
                || fact.getWarehouseName().isBlank()) {
            displayErrors.add("warehouse snapshot incomplete: " + productSkuKey(target));
            return;
        }
        String previous = warehouses.putIfAbsent(fact.getWarehouseId(), fact.getWarehouseName());
        if (previous != null && !Objects.equals(previous, fact.getWarehouseName())) {
            displayErrors.add("warehouse snapshot conflict: " + fact.getWarehouseId());
        }
    }

    private String productSkuKey(TraceTarget target) {
        return OutboundExecutionDisplayResult.productSkuKey(
                target.product().getOutboundDeliveryProductId(), target.sku().getSkuPdId());
    }

    private OutboundExecutionDisplayResult displayResult(Map<String, List<String>> warehouseNames,
                                                         List<String> displayErrors) {
        return new OutboundExecutionDisplayResult(warehouseNames,
                displayErrors.stream().distinct().toList());
    }

    /**
     * 查询任意出库执行单据的物理库存来源，并按最终来源单据汇总。
     *
     * @param request 溯源请求，需提供组织、来源单据、执行单据与查询产品行
     * @return 查询行键到最终来源汇总结果的映射，无可查行时返回空映射
     */
    public Map<String, List<OutboundSourceTraceResult>> trace(OutboundSourceTraceRequest request) {
        if (request == null || request.orgId() == null || request.sourceBill() == null
                || request.executionBill() == null || CollUtil.isEmpty(request.lines())) {
            return Collections.emptyMap();
        }
        List<TraceLine> lines = request.lines().stream().filter(Objects::nonNull).toList();
        if (lines.isEmpty()) {
            return Collections.emptyMap();
        }
        List<OutboundExecutionInventoryRespDto> facts = queryFacts(request.orgId(), request.sourceBill(),
                request.executionBill(), lines, request.completed());
        InboundLookup lookup = loadInboundLookup(facts);
        Map<String, List<OutboundExecutionInventoryRespDto>> factsByLine = facts.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(this::factLineKey));
        Map<String, List<OutboundSourceTraceResult>> result = new LinkedHashMap<>();
        for (TraceLine line : lines) {
            List<PhysicalSource> sources = factsByLine.getOrDefault(line.key(), List.of()).stream()
                    .map(fact -> resolvePhysicalSource(request.completed(), fact, lookup))
                    .filter(Objects::nonNull)
                    .filter(source -> source.quantity().signum() > 0)
                    .toList();
            if (sources.isEmpty()) {
                result.putIfAbsent(line.key(), List.of());
                continue;
            }
            Map<FinalSourceKey, SourceAccumulator> grouped = new LinkedHashMap<>();
            for (PhysicalSource source : sources) {
                grouped.computeIfAbsent(source.sourceKey(), ignored -> new SourceAccumulator(source)).add(source);
            }
            result.put(line.key(), grouped.values().stream().map(SourceAccumulator::toResult).toList());
        }
        return result;
    }

    private Map<TraceLineKey, TraceTarget> buildTargets(WmsOutboundDeliveryBase delivery,
                                                         List<WmsOutboundDeliveryProduct> productRows,
                                                         Map<Long, WmsOutboundProductVo> productVoById,
                                                         List<String> displayErrors) {
        return buildTargets(delivery, productRows, productVoById, displayErrors, false);
    }

    /**
     * 复用既有来源行与历史身份适配，仅在查询拣货时固定使用分配行锚。
     */
    private Map<TraceLineKey, TraceTarget> buildTargets(WmsOutboundDeliveryBase delivery,
                                                        List<WmsOutboundDeliveryProduct> productRows,
                                                        Map<Long, WmsOutboundProductVo> productVoById,
                                                        List<String> displayErrors, boolean pickingSource) {
        Map<TraceLineKey, TraceTarget> targets = new LinkedHashMap<>();
        Map<SourceProductKey, Long> sourceLines = sourceProductLines(productRows);
        Map<SourceProductKey, Long> invoiceLines = invoiceExecutionLines(delivery);
        Map<SourceProductKey, Long> packingLines = packingExecutionLines(delivery);
        // 售后补发链占用身份按售后单循环外预解析（源单四元组与占用域行映射整单只查一次），避免循环内查库。
        // 占用身份从出库单来源链解析（19→拣配→出运计划 / 18→出运计划 的 sourceOrder*），
        // 出库产品行的 saleOrder* 始终是源销售订单域，不能用于判断占用域
        Map<Long, SourceOrderKey> afterSalesSourceByOrder = new HashMap<>();
        WmsInvoiceBase occupancyInvoice = occupancyInvoice(delivery);
        SourceOrderKey occupancySource = null;
        Map<SourceProductKey, Long> afterSalesOccupancyLines = Map.of();
        Map<SourceProductKey, Long> afterSalesAnchorLines = Map.of();
        Map<String, List<Long>> historicalSourceLines = Map.of();
        if (occupancyInvoice != null && Objects.equals(occupancyInvoice.getSourceOrderType(),
                BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            occupancySource = new SourceOrderKey(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue(),
                    occupancyInvoice.getSourceOrderId(), occupancyInvoice.getSourceOrderCode(),
                    occupancyInvoice.getSourceCreateBy());
            afterSalesSourceByOrder.put(occupancyInvoice.getSourceOrderId(), occupancySource);
            // 占用域源行=售后单 SPU 行（预留/分配/流水的源行口径），执行行锚=出运计划产品行
            afterSalesOccupancyLines = afterSalesOccupancyLines(delivery, occupancyInvoice.getSourceOrderId());
            historicalSourceLines = historicalAfterSalesLines(delivery, occupancyInvoice.getSourceOrderId(),
                    afterSalesOccupancyLines);
            afterSalesAnchorLines = occupiedInvoiceLines(occupancyInvoice);
        }
        boolean completed = !pickingSource && physicalFactsDisplayed(delivery.getBillStatus());
        for (WmsOutboundDeliveryProduct productRow : productRows) {
            WmsOutboundProductVo product = productVoById.get(productRow.getOutboundDeliveryProductId());
            if (product == null) {
                displayErrors.add("outbound product row is not assembled: "
                        + productRow.getOutboundDeliveryProductId());
                continue;
            }
            if (CollUtil.isEmpty(product.getSkuInfoVos())) {
                displayErrors.add("outbound product SKU is empty: "
                        + productRow.getOutboundDeliveryProductId());
                continue;
            }
            SourceProductKey productKey = new SourceProductKey(productRow.getSaleOrderType(),
                    productRow.getSaleOrderId(), productRow.getPdId());
            Long sourceLineId = validLineId(sourceLines.get(productKey));
            // 查询键按 WMS 占用单据身份域解析：销售订单链（内销/出口直发与拣配）占用=销售订单 12/13，
            // 源行=销售订单产品行；售后补发链占用=售后服务单 40（预留/分配/流水键族整体在售后单域），
            // 源行=售后单 SPU 行（与入库补占 TX-049 口径一致）。展示身份保持出库产品行的销售订单域不变。
            boolean afterSalesOccupied = occupancySource != null;
            SourceOrderKey querySource = afterSalesOccupied
                    ? occupancySource
                    : new SourceOrderKey(productRow.getSaleOrderType(), productRow.getSaleOrderId(),
                    productRow.getSaleOrderCode(), productRow.getSalePreparedBy());
            SourceProductKey queryProductKey = afterSalesOccupied
                    ? new SourceProductKey(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue(),
                    occupancySource.id(), productRow.getPdId()) : productKey;
            Long querySourceLineId = afterSalesOccupied
                    ? validLineId(afterSalesOccupancyLines.get(queryProductKey)) : sourceLineId;
            // 执行行锚按占用域的行映射解析：出库产品行的 saleOrder* 始终是源销售订单域，
            // 售后链需以售后单身份取出运计划行映射（循环外已预解析）
            Map<SourceProductKey, Long> anchorInvoiceLines = afterSalesOccupied
                    ? afterSalesAnchorLines : invoiceLines;
            Map<SourceProductKey, Long> anchorPackingLines = afterSalesOccupied
                    ? afterSalesAnchorLines : packingLines;
            // 直发出库单（来源=出运计划单）的执行行锚是出运计划产品行，与在线写入口径一致；
            // 拣配链完成态锚出库单产品行，未完成态锚出运计划产品行（拣配分配锚点）
            Long executionLineId = validLineId(Objects.equals(delivery.getSourceBillType(),
                    BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue()) ? anchorInvoiceLines.get(queryProductKey)
                    : completed ? productRow.getOutboundDeliveryProductId()
                    : anchorPackingLines.get(queryProductKey));
            // 历史直发出库单的流水由迁移回放生成，执行行锚是出库单产品行（与在线出运计划锚不同口径），
            // 将出库产品行作为另一合法执行行键，统一匹配两种口径，不遗漏混合事实
            TraceLineKey alternateBase = null;
            if (Objects.equals(delivery.getSourceBillType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())
                    && querySourceLineId != null) {
                alternateBase = new TraceLineKey(querySource.type(), querySource.id(),
                        querySourceLineId, validLineId(productRow.getOutboundDeliveryProductId()),
                        productRow.getPdId(), null);
            }
            for (WmsOutboundProductSkuInfoVo sku : product.getSkuInfoVos()) {
                TraceLineKey key = new TraceLineKey(querySource.type(), querySource.id(),
                        querySourceLineId, executionLineId, productRow.getPdId(), sku.getSkuPdId());
                boolean queryable = querySourceLineId != null && executionLineId != null;
                TraceLineKey targetAlternateKey = alternateBase == null ? null
                        : new TraceLineKey(alternateBase.sourceType(), alternateBase.sourceId(),
                        alternateBase.sourceLineId(), alternateBase.executionLineId(),
                        alternateBase.pdId(), sku.getSkuPdId());
                List<Long> sourceLineIds = Stream.concat(Stream.of(querySourceLineId), historicalSourceLines
                                .getOrDefault(querySourceLineId + ":" + sku.getSkuPdId(), List.of()).stream())
                        .filter(JHLongUtil::isNotNullOrZero).distinct().toList();
                TraceTarget target = new TraceTarget(key, targetAlternateKey, sourceLineIds, querySource,
                        new SourceOrderKey(productRow.getSaleOrderType(), productRow.getSaleOrderId(),
                                productRow.getSaleOrderCode(), productRow.getSalePreparedBy()),
                        product, sku, queryable);
                if (targets.putIfAbsent(key, target) != null && !pickingSource) {
                    mark(sku, DATA_INCOMPLETE, "duplicate outbound trace line");
                    displayErrors.add("duplicate outbound execution product line: "
                            + productRow.getOutboundDeliveryProductId() + ":" + sku.getSkuPdId());
                } else if (!queryable && !pickingSource) {
                    mark(sku, DATA_INCOMPLETE, "source or execution product line missing");
                    sku.setSupplyInfos(Collections.emptyList());
                    displayErrors.add("source or execution product line missing: "
                            + productRow.getOutboundDeliveryProductId() + ":" + sku.getSkuPdId());
                }
            }
        }
        return targets;
    }

    private Map<SourceProductKey, Long> sourceProductLines(List<WmsOutboundDeliveryProduct> products) {
        Map<SourceProductKey, Long> result = new HashMap<>();
        Set<SourceOrderKey> orders = products.stream().map(product -> new SourceOrderKey(
                product.getSaleOrderType(), product.getSaleOrderId(), product.getSaleOrderCode(),
                product.getSalePreparedBy())).collect(Collectors.toSet());
        for (SourceOrderKey order : orders) {
            if (order.type() == null || order.id() == null) {
                continue;
            }
            // 溯源仅需订单产品行 ID 与 pdId，使用轻量查询，避免详情查询触发可用库存的 WMS 远程调用
            if (Objects.equals(order.type(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
                domesticOrderProductService.listPdLightweightByOrderId(order.id()).forEach(product ->
                        putUniqueLine(result, new SourceProductKey(order.type(), order.id(), product.getPdId()),
                                product.getId()));
            } else if (Objects.equals(order.type(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
                exportOrderProductService.listPdLightweightByOrderId(order.id()).forEach(product ->
                        putUniqueLine(result, new SourceProductKey(order.type(), order.id(), product.getPdId()),
                                product.getId()));
            } else if (Objects.equals(order.type(), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
                afterSalesOrderProductSpuService.list(new LambdaQueryWrapper<BizAfterSalesOrderProductSpu>()
                                .eq(BizAfterSalesOrderProductSpu::getBillId, order.id()))
                        .forEach(product -> putUniqueLine(result,
                                new SourceProductKey(order.type(), order.id(), product.getPdId()), product.getId()));
            }
        }
        return result;
    }

    /**
     * 按占用域（售后单）解析其预留/分配/流水的源行映射：售后单 SPU 产品行
     * （与入库补占预留 TX-049 口径一致）。
     *
     * @param delivery 当前出库单，用于限制组织与租户
     * @param afterSalesOrderId 售后服务单 ID
     * @return 售后单 + 产品到售后单 SPU 行的映射
     */
    private Map<SourceProductKey, Long> afterSalesOccupancyLines(WmsOutboundDeliveryBase delivery,
                                                                 Long afterSalesOrderId) {
        Map<SourceProductKey, Long> result = new HashMap<>();
        afterSalesOrderProductSpuService.list(new LambdaQueryWrapper<BizAfterSalesOrderProductSpu>()
                        .eq(BizAfterSalesOrderProductSpu::getBillId, afterSalesOrderId)
                        .eq(BizAfterSalesOrderProductSpu::getOrgId, delivery.getOrgId())).stream()
                .filter(product -> Objects.equals(product.getTenantId(), delivery.getTenantId()))
                .forEach(product -> putUniqueLine(result,
                        new SourceProductKey(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue(),
                                afterSalesOrderId, product.getPdId()), product.getId()));
        return result;
    }

    /**
     * 仅加载当前组织、售后单及已确认父SPU下的历史SKU行，保留SKU粒度，禁止按产品猜测旧行。
     *
     * @param delivery          当前出库单
     * @param afterSalesOrderId 占用域售后单
     * @param sourceLines       已校验唯一性的售后SPU行
     * @return 父SPU行与SKU产品到历史SKU行号的映射
     */
    private Map<String, List<Long>> historicalAfterSalesLines(WmsOutboundDeliveryBase delivery,
                                                              Long afterSalesOrderId,
                                                              Map<SourceProductKey, Long> sourceLines) {
        List<Long> spuIds = sourceLines.values().stream().map(this::validLineId)
                .filter(JHLongUtil::isNotNullOrZero).distinct().toList();
        if (spuIds.isEmpty()) {
            return Map.of();
        }
        return afterSalesOrderProductSkuService.list(new LambdaQueryWrapper<BizAfterSalesOrderProductSku>()
                        .eq(BizAfterSalesOrderProductSku::getOrgId, delivery.getOrgId())
                        .eq(BizAfterSalesOrderProductSku::getBillId, afterSalesOrderId)
                        .in(BizAfterSalesOrderProductSku::getBillProductSpuId, spuIds)).stream()
                .filter(row -> Objects.equals(row.getTenantId(), delivery.getTenantId()))
                .filter(row -> JHLongUtil.isNotNullOrZero(row.getId())
                        && JHLongUtil.isNotNullOrZero(row.getSkuPdId()))
                .collect(Collectors.groupingBy(row -> row.getBillProductSpuId() + ":" + row.getSkuPdId(),
                        Collectors.mapping(BizAfterSalesOrderProductSku::getId, Collectors.toList())));
    }

    /**
     * 按完整来源及执行键匹配事实；键去重后每个返回事实只消费一次，不按批次去重以免丢失真实分摊。
     *
     * @param target      当前出库SKU目标
     * @param factsByLine 按WMS原始完整行键分组的事实
     * @return 同一目标所有合法来源行、执行行的事实
     */
    private List<OutboundExecutionInventoryRespDto> matchingFacts(TraceTarget target,
                                                                  Map<TraceLineKey, List<OutboundExecutionInventoryRespDto>> factsByLine) {
        Stream<Long> executionLines = target.alternateKey() == null
                ? Stream.of(target.key().executionLineId())
                : Stream.of(target.key().executionLineId(), target.alternateKey().executionLineId());
        List<Long> executionLineIds = executionLines.distinct().toList();
        return target.sourceLineIds().stream()
                .flatMap(sourceLineId -> executionLineIds.stream().map(executionLineId ->
                        new TraceLineKey(target.key().sourceType(), target.key().sourceId(), sourceLineId,
                                executionLineId, target.key().pdId(), target.key().skuPdId())))
                .distinct()
                .flatMap(key -> factsByLine.getOrDefault(key, List.of()).stream())
                .toList();
    }

    /**
     * 解析出库单的占用单据身份（出运计划）：非直发出库单来源=拣配包装单（19），经
     * 拣配单的 sourceOrderId 定位出运计划；直发出库单来源=出运计划单（18）自身。
     * 出运计划的 sourceOrder* 即 WMS 占用单据身份（内销/出口=销售订单，售后补发=售后服务单）。
     *
     * @param delivery 出库单
     * @return 占用域出运计划单头；来源类型不支持时返回 null
     */
    private WmsInvoiceBase occupancyInvoice(WmsOutboundDeliveryBase delivery) {
        if (Objects.equals(delivery.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())) {
            WmsPackingBase packing = packingBaseService.getById(delivery.getSourceBillId());
            return packing == null || packing.getSourceOrderId() == null
                    ? null : invoiceBaseMapper.selectById(packing.getSourceOrderId());
        }
        if (Objects.equals(delivery.getSourceBillType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())) {
            return invoiceBaseMapper.selectById(delivery.getSourceBillId());
        }
        return null;
    }

    /**
     * 按当前出运计划解析售后占用域的执行行：分配与拣货的行锚属于当前出运计划，
     * 同一售后单的其他出运计划不能参与匹配，否则分批补发会被误判为同产品多行。
     *
     * @param invoice 当前出库单来源链解析出的出运计划
     * @return 售后单 + 产品到出运计划产品行的映射
     */
    private Map<SourceProductKey, Long> occupiedInvoiceLines(WmsInvoiceBase invoice) {
        Map<SourceProductKey, Long> result = new HashMap<>();
        // 执行单据已经确定当前出运计划，只加载该单；售后单身份仍作为 WMS 占用查询身份。
        for (WmsInvoiceProduct product : invoiceProductService.queryByOrderId(invoice.getInvoiceId())) {
            putUniqueLine(result, new SourceProductKey(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue(),
                    invoice.getSourceOrderId(), product.getPdId()), product.getInvoiceProductId());
        }
        return result;
    }

    /**
     * 直发出库单的执行行映射。
     *
     * <p>出运计划直接生成的出库单（来源=出运计划单）即工厂直发链路：直发分配、拣货与
     * 物理出库流水的执行行（inventory_movement_detail.execution_line_id）均锚定出运计划
     * 产品行，与普通链路出库完成后锚定出库单产品行不同；溯源执行行必须与 WMS 写入口径
     * 一致，否则按执行行收敛查不到分配与出库事实，供货信息恒为空。</p>
     *
     * @param delivery 出库单
     * @return 销售订单 + 产品到出运计划产品行的映射
     */
    private Map<SourceProductKey, Long> invoiceExecutionLines(WmsOutboundDeliveryBase delivery) {
        if (!Objects.equals(delivery.getSourceBillType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())) {
            return Collections.emptyMap();
        }
        // 直发出库单的 sourceBillId 即出运计划 invoiceId
        Map<SourceProductKey, Long> result = new HashMap<>();
        for (WmsInvoiceProduct product : invoiceProductService.queryByOrderId(delivery.getSourceBillId())) {
            putUniqueLine(result, new SourceProductKey(product.getSaleType(), product.getSaleId(), product.getPdId()),
                    product.getInvoiceProductId());
        }
        return result;
    }

    private Map<SourceProductKey, Long> packingExecutionLines(WmsOutboundDeliveryBase delivery) {
        if (!Objects.equals(delivery.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())) {
            return Collections.emptyMap();
        }
        // 分配与拣货的行锚是发货单产品行（invoice_product_id，按订单+产品唯一），不是拣配包装单产品行；
        // 溯源执行行必须与 WMS 分配落库的 execution_line_id 同口径，否则按执行行收敛查不到分配、供货信息恒为空
        WmsPackingBase packing = packingBaseService.getById(delivery.getSourceBillId());
        WmsInvoiceBase invoice = packing == null || packing.getSourceOrderId() == null
                ? null : invoiceBaseMapper.selectById(packing.getSourceOrderId());
        if (invoice == null) {
            return Collections.emptyMap();
        }
        Map<SourceProductKey, Long> result = new HashMap<>();
        for (WmsInvoiceProduct product : invoiceProductService.queryByOrderId(invoice.getInvoiceId())) {
            putUniqueLine(result, new SourceProductKey(product.getSaleType(), product.getSaleId(), product.getPdId()),
                    product.getInvoiceProductId());
        }
        return result;
    }

    private void putUniqueLine(Map<SourceProductKey, Long> lines, SourceProductKey key, Long lineId) {
        if (key.type() == null || key.id() == null || key.pdId() == null || lineId == null) {
            return;
        }
        lines.merge(key, lineId, (previous, current) -> Objects.equals(previous, current)
                ? previous : AMBIGUOUS_LINE_ID);
    }

    private Long validLineId(Long lineId) {
        return lineId == null || lineId == AMBIGUOUS_LINE_ID ? null : lineId;
    }

    private List<OutboundExecutionInventoryRespDto> queryFacts(WmsOutboundDeliveryBase delivery,
                                                                ExecutionBillInfoDto executionBill,
                                                               List<SourceOrderKey> sources,
                                                                List<TraceTarget> targets) {
        return queryFacts(delivery, executionBill, sources, targets, false);
    }

    /**
     * 拣货来源与历史出库来源复用同一精确查询范围，拣货查询不随出库状态改变。
     */
    private List<OutboundExecutionInventoryRespDto> queryFacts(WmsOutboundDeliveryBase delivery,
                                                               ExecutionBillInfoDto executionBill,
                                                               List<SourceOrderKey> sources,
                                                               List<TraceTarget> targets, boolean pickingSource) {
        if (sources.isEmpty() || targets.isEmpty()) {
            return Collections.emptyList();
        }
        OutboundExecutionInventoryBatchQueryReqDto request = new OutboundExecutionInventoryBatchQueryReqDto();
        request.setOrgId(delivery.getOrgId());
        List<BusinessBillInfoDto> sourceBills = sources.stream().map(this::sourceBill).toList();
        request.setSourceBill(sourceBills.size() == 1 ? sourceBills.get(0) : null);
        request.setSourceBills(sourceBills);
        request.setExecutionBill(executionBill);
        request.setSourceBillProductIds(targets.stream().flatMap(target -> target.sourceLineIds().stream())
                .distinct().toList());
        // 历史直发出库单的迁移流水执行行锚是出库产品行，与在线出运计划产品行锚不同口径：
        // 执行行过滤并入两种锚，保证两种口径的流水都能召回，行键匹配再按两种严格执行行键收敛
        request.setExecutionBillProductIds(targets.stream()
                .flatMap(target -> target.alternateKey() == null
                        ? Stream.of(target.key().executionLineId())
                        : Stream.of(target.key().executionLineId(),
                        target.alternateKey().executionLineId()))
                .filter(Objects::nonNull)
                .distinct().toList());
        request.setSkuPdIds(targets.stream().map(target -> target.key().skuPdId()).distinct().toList());
        // 来源单/行、执行单/行和商品已精确收敛；履约方式不用于推定实际物理仓别。
        // 一次召回完整货源，不能仅在查空时补查直发仓，否则混合仓别仍会漏读。
        if (!physicalFactsDisplayed(delivery.getBillStatus())
                && Objects.equals(delivery.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())) {
            // 草稿按本JP原拣货隔离，再按采购来源聚合，避免非直发7混入兄弟直发3。
            request.setPickingExecutionBill(executionBill);
            request.setWarehouseTypes(List.of(1));
        } else if (!actualWarehouseFactsDisplayed(delivery.getBillStatus())) {
            request.setWarehouseTypes(Boolean.TRUE.equals(delivery.getIsFactoryDirect())
                    ? List.of(FACTORY_DIRECT_WAREHOUSE_TYPE) : List.of(1, GIFT_WAREHOUSE_TYPE, 3));
        }
        request.setIncludeClosed(!pickingSource && physicalFactsDisplayed(delivery.getBillStatus()));
        // 已作废出库单溯源：出库已被冲销净零，按作废前原始出库量召回来源
        request.setIncludeReversedOutbound(Objects.equals(delivery.getBillStatus(),
                WmsOutboundStatusEnum.CANCELLED.getValue()));
        return remoteQueryService.outboundExecutionInventoryBatchQuery(request);
    }

    private List<OutboundExecutionInventoryRespDto> queryFacts(Long orgId, BusinessBillInfoDto sourceBill,
                                                                 ExecutionBillInfoDto executionBill,
                                                               List<TraceLine> lines,
                                                               boolean completed) {
        OutboundExecutionInventoryBatchQueryReqDto request = new OutboundExecutionInventoryBatchQueryReqDto();
        request.setOrgId(orgId);
        request.setSourceBill(sourceBill);
        request.setExecutionBill(executionBill);
        request.setSourceBillProductIds(lines.stream().map(TraceLine::sourceLineId).distinct().toList());
        request.setExecutionBillProductIds(lines.stream().map(TraceLine::executionLineId).distinct().toList());
        request.setSkuPdIds(lines.stream().map(TraceLine::skuPdId).distinct().toList());
        request.setIncludeClosed(completed);
        return remoteQueryService.outboundExecutionInventoryBatchQuery(request);
    }

    private String factLineKey(OutboundExecutionInventoryRespDto fact) {
        return traceLineKey(fact.getSourceLineId(), fact.getExecutionLineId(), fact.getPdId(), fact.getSkuPdId());
    }

    private static String traceLineKey(Long sourceLineId, Long executionLineId, Long pdId, Long skuPdId) {
        return sourceLineId + ":" + executionLineId + ":" + pdId + ":" + skuPdId;
    }

    private ExecutionBillInfoDto executionBill(WmsOutboundDeliveryBase delivery) {
        // 已出库与已作废都以物理出库事实溯源，执行单据=销售出库单
        if (physicalFactsDisplayed(delivery.getBillStatus())) {
            return executionBill(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue(), delivery.getBillId(),
                    delivery.getBillCode(), delivery.getPreparedBy());
        }
        if (Objects.equals(delivery.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())) {
            WmsPackingBase packing = packingBaseService.getById(delivery.getSourceBillId());
            // 包装单可能由系统代生成，createBy 为系统标识；执行单据制单人口径与流水写入一致取制单人
            return packing == null ? null : executionBill(BizSourceBillTypeEnum.PACKING_SHEET.getValue(),
                    packing.getPackingId(), packing.getBillCode(), packing.getPreparedBy());
        }
        if (Objects.equals(delivery.getSourceBillType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())) {
            return executionBill(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue(), delivery.getBillId(),
                    delivery.getBillCode(), delivery.getPreparedBy());
        }
        return null;
    }

    private ExecutionBillInfoDto executionBill(Integer type, Long id, String code, Long creatorId) {
        if (type == null || id == null || code == null || creatorId == null) {
            return null;
        }
        ExecutionBillInfoDto bill = new ExecutionBillInfoDto();
        bill.setExecutionBillType(type);
        bill.setExecutionBillId(id);
        bill.setExecutionBillCode(code);
        bill.setExecutionBillCreatorId(creatorId);
        return bill;
    }

    private void applyFacts(WmsOutboundDeliveryBase delivery,
                            Map<TraceLineKey, TraceTarget> targets,
                            List<OutboundExecutionInventoryRespDto> facts) {
        InboundLookup lookup = loadInboundLookup(facts);
        Map<TraceLineKey, List<OutboundExecutionInventoryRespDto>> factsByLine = facts.stream()
                .filter(Objects::nonNull)
                .filter(fact -> fact.getSourceBill() != null)
                .collect(Collectors.groupingBy(fact -> new TraceLineKey(fact.getSourceBill().getBusinessBillType(),
                        fact.getSourceBill().getBusinessBillId(), fact.getSourceLineId(), fact.getExecutionLineId(),
                        fact.getPdId(), fact.getSkuPdId())));
        for (TraceTarget target : targets.values()) {
            if (!target.queryable() || QUERY_FAILED.equals(target.sku().getSourceTraceStatus())
                    || DATA_INCOMPLETE.equals(target.sku().getSourceTraceStatus())
                    && CollUtil.isEmpty(target.sku().getSupplyInfos())) {
                continue;
            }
            List<OutboundExecutionInventoryRespDto> lineFacts = matchingFacts(target, factsByLine);
            List<PhysicalSource> sources = lineFacts.stream()
                    .map(fact -> resolvePhysicalSource(delivery, fact, lookup))
                    .filter(Objects::nonNull)
                    .filter(source -> source.quantity().signum() > 0)
                    .toList();
            if (sources.isEmpty()) {
                mark(target.sku(), EMPTY, null);
                target.sku().setSupplyInfos(Collections.emptyList());
                continue;
            }
            Map<FinalSourceKey, SourceAccumulator> grouped = new LinkedHashMap<>();
            for (PhysicalSource source : sources) {
                grouped.computeIfAbsent(source.sourceKey(), key -> new SourceAccumulator(source))
                        .add(source);
            }
            // 赠品分摊与展示都按来源类型+单据 ID 稳定排序，避免事实返回顺序影响分摊结果
            List<SourceAccumulator> ordered = grouped.values().stream()
                    .sorted(Comparator.comparing((SourceAccumulator accumulator) -> accumulator.first.sourceKey().type(),
                                    Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(accumulator -> accumulator.first.sourceKey().id(),
                                    Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(accumulator -> accumulator.first.sourceKey().fallbackKey(),
                                    Comparator.nullsLast(Comparator.naturalOrder())))
                    .toList();
            allocateGiveaway(target, ordered);
            List<WmsOutboundSaleSupplyInfoVo> supplyInfos = ordered.stream()
                    .map(accumulator -> accumulator.toVo(target))
                    .toList();
            target.sku().setSupplyInfos(supplyInfos);
            boolean incomplete = supplyInfos.stream().anyMatch(info -> !NORMAL.equals(info.getSourceDataStatus()));
            mark(target.sku(), incomplete ? DATA_INCOMPLETE : NORMAL, null);
        }
    }

    /**
     * 按出库 SKU 行的业务赠品数分摊到来源组：标品优先占满各来源量，余量归赠品。
     * 赠品改造后与标品同仓混合分配，事实仓别不再标识赠品；基数以溯源总量封顶，
     * 避免分配不足时赠品超出来源量。
     */
    private void allocateGiveaway(TraceTarget target, Collection<SourceAccumulator> accumulators) {
        BigDecimal total = accumulators.stream().map(accumulator -> accumulator.quantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal giveaway = positive(target.sku().getGiveawayQuantity()).min(total);
        BigDecimal remainingStandard = total.subtract(giveaway);
        for (SourceAccumulator accumulator : accumulators) {
            BigDecimal standard = remainingStandard.min(accumulator.quantity);
            accumulator.giftQuantity = giveaway.min(accumulator.quantity.subtract(standard));
            remainingStandard = remainingStandard.subtract(standard);
            giveaway = giveaway.subtract(accumulator.giftQuantity);
        }
    }

    private PhysicalSource resolvePhysicalSource(WmsOutboundDeliveryBase delivery,
                                                 OutboundExecutionInventoryRespDto fact,
                                                 InboundLookup lookup) {
        return resolvePhysicalSource(physicalFactsDisplayed(delivery.getBillStatus()),
                Objects.equals(delivery.getBillStatus(), WmsOutboundStatusEnum.CANCELLED.getValue()),
                fact, lookup);
    }

    private PhysicalSource resolvePhysicalSource(boolean completed, OutboundExecutionInventoryRespDto fact,
                                                 InboundLookup lookup) {
        return resolvePhysicalSource(completed, false, fact, lookup);
    }

    /**
     * 解析单条出库执行事实的物理来源。
     *
     * @param completed     是否按物理出库事实展示（已出库/已作废）
     * @param cancelledBill 是否已作废出库单：作废时分配已被取消置零、出库已被冲销净零，
     *                      有效分配与原始出库量的差异是作废的预期结果，豁免数量一致性降级
     * @param fact          出库执行事实
     * @param lookup        入库单据查找
     * @return 物理来源
     */
    private PhysicalSource resolvePhysicalSource(boolean completed, boolean cancelledBill,
                                                 OutboundExecutionInventoryRespDto fact,
                                                 InboundLookup lookup) {
        BigDecimal effective = positive(fact.getEffectiveAllocationQty());
        BigDecimal outbound = positive(fact.getOutboundQty());
        BigDecimal quantity = completed ? outbound : effective;
        boolean quantityInconsistent = completed && !cancelledBill && effective.compareTo(outbound) != 0;
        InboundBillInfoDto bill = fact.getSystemBatchInboundBill();
        InboundBillProductInfoDto product = fact.getSystemBatchInboundBillProduct();
        if (bill == null || product == null || bill.getInboundBillType() == null
                || bill.getInboundBillId() == null || product.getInboundBillPdId() == null) {
            if (Objects.equals(fact.getSystemBatchType(), 5)
                    || Objects.equals(fact.getSystemBatchType(), 6)) {
                return historicalSource(fact, quantity, quantityInconsistent);
            }
            return unresolved(fact, quantity, quantityInconsistent, "SYSTEM_BATCH_SOURCE_MISSING");
        }
        return switch (bill.getInboundBillType()) {
            case 11 -> purchaseSource(fact, quantity, quantityInconsistent, bill, product, lookup);
            case 108 -> productionSource(fact, quantity, quantityInconsistent, bill, product, lookup);
            case 111 -> outsourcingSource(fact, quantity, quantityInconsistent, bill, product, lookup);
            case 14 -> otherInboundSource(fact, quantity, quantityInconsistent, bill, product, lookup);
            default -> unresolved(fact, quantity, quantityInconsistent, "UNSUPPORTED_INBOUND_SOURCE");
        };
    }

    private PhysicalSource purchaseSource(OutboundExecutionInventoryRespDto fact,
                                          BigDecimal quantity,
                                          boolean quantityInconsistent,
                                          InboundBillInfoDto bill,
                                          InboundBillProductInfoDto productInfo,
                                          InboundLookup lookup) {
        WmsEntryBase entry = lookup.purchaseBills().get(bill.getInboundBillId());
        WmsEntryProduct product = lookup.purchaseProducts().get(productInfo.getInboundBillPdId());
        if (entry == null || product == null || !Objects.equals(product.getOrderId(), entry.getEntryId())
                || !Objects.equals(entry.getSourceBillType(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())
                || !sameProduct(fact, product.getPdId(), product.getSkuPdId())) {
            return unresolved(fact, quantity, quantityInconsistent, "STANDARD_INBOUND_NOT_FOUND");
        }
        return resolved(fact, quantity, quantityInconsistent,
                new ResolvedSource(new FinalSourceKey(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(),
                        entry.getSourceBillId(), null), entry.getSourceBillCode(), entry.getSourceBillPreparedName(),
                        entry.getEntryId(), product.getEntryUnitPrice(), unitCost(product.getCostUnitPrice(),
                        product.getEntryCost(), product.getWarehouseEntryCount()), bill));
    }

    private PhysicalSource productionSource(OutboundExecutionInventoryRespDto fact,
                                            BigDecimal quantity,
                                            boolean quantityInconsistent,
                                            InboundBillInfoDto bill,
                                            InboundBillProductInfoDto productInfo,
                                            InboundLookup lookup) {
        PmProductionEntry entry = lookup.productionBills().get(bill.getInboundBillId());
        PmProductionEntryProduct product = lookup.productionProducts().get(productInfo.getInboundBillPdId());
        if (entry == null || product == null || !Objects.equals(product.getOrderId(), entry.getEntryId())
                || !Objects.equals(entry.getSourceBillType(), BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue())
                || !sameProduct(fact, product.getPdId(), product.getSkuPdId())) {
            return unresolved(fact, quantity, quantityInconsistent, "STANDARD_INBOUND_NOT_FOUND");
        }
        return resolved(fact, quantity, quantityInconsistent,
                new ResolvedSource(new FinalSourceKey(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(),
                        entry.getSourceBillId(), null), entry.getSourceBillCode(), entry.getSourceBillPreparedName(),
                        entry.getEntryId(), product.getEntryUnitPrice(), unitCost(null, product.getEntryCost(),
                        product.getEntryCount()), bill));
    }

    private PhysicalSource outsourcingSource(OutboundExecutionInventoryRespDto fact,
                                             BigDecimal quantity,
                                             boolean quantityInconsistent,
                                             InboundBillInfoDto bill,
                                             InboundBillProductInfoDto productInfo,
                                             InboundLookup lookup) {
        PmOutsourcingEntry entry = lookup.outsourcingBills().get(bill.getInboundBillId());
        PmOutsourcingEntryProduct product = lookup.outsourcingProducts().get(productInfo.getInboundBillPdId());
        if (entry == null || product == null || !Objects.equals(product.getOrderId(), entry.getEntryId())
                || !Objects.equals(entry.getSourceBillType(), BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue())
                || !sameProduct(fact, product.getPdId(), product.getSkuPdId())) {
            return unresolved(fact, quantity, quantityInconsistent, "STANDARD_INBOUND_NOT_FOUND");
        }
        return resolved(fact, quantity, quantityInconsistent,
                new ResolvedSource(new FinalSourceKey(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(),
                        entry.getSourceBillId(), null), entry.getSourceBillCode(), entry.getSourceBillPreparedName(),
                        entry.getEntryId(), product.getEntryUnitPrice(), unitCost(null, product.getEntryCost(),
                        product.getEntryCount()), bill));
    }

    private PhysicalSource otherInboundSource(OutboundExecutionInventoryRespDto fact,
                                              BigDecimal quantity,
                                              boolean quantityInconsistent,
                                              InboundBillInfoDto bill,
                                              InboundBillProductInfoDto productInfo,
                                              InboundLookup lookup) {
        WmsOtherInOrder entry = lookup.otherBills().get(bill.getInboundBillId());
        WmsOtherInProduct product = lookup.otherProducts().get(productInfo.getInboundBillPdId());
        if (entry == null || product == null || !Objects.equals(product.getOrderId(), entry.getOtherId())
                || !sameProduct(fact, product.getPdId(), product.getSkuPdId())) {
            return unresolved(fact, quantity, quantityInconsistent, "STANDARD_INBOUND_NOT_FOUND");
        }
        return resolved(fact, quantity, quantityInconsistent,
                new ResolvedSource(new FinalSourceKey(BizSourceBillTypeEnum.OTHER_ENTRY_ORDER.getValue(),
                        entry.getOtherId(), null), entry.getBillCode(), entry.getPreparedName(), entry.getOtherId(),
                        product.getEntryUnitPrice(), unitCost(null, product.getEntryCost(),
                        product.getArrivalCount()), bill));
    }

    private PhysicalSource resolved(OutboundExecutionInventoryRespDto fact,
                                    BigDecimal quantity,
                                    boolean quantityInconsistent,
                                    ResolvedSource source) {
        String status = source.sourceKey().id() == null ? DATA_INCOMPLETE
                : quantityInconsistent ? "QUANTITY_INCONSISTENT" : NORMAL;
        FinalSourceKey effectiveKey = source.sourceKey().id() == null
                ? new FinalSourceKey(source.inboundBill().getInboundBillType(),
                source.inboundBill().getInboundBillId(), null) : source.sourceKey();
        return new PhysicalSource(effectiveKey, source.sourceCode(), source.sourcePreparedName(),
                source.standardInboundId(), source.inboundBill().getInboundBillType(),
                quantity, source.entryUnitPrice(), source.entryUnitCost(),
                fact.getSystemBatchNo(), status);
    }

    private PhysicalSource historicalSource(OutboundExecutionInventoryRespDto fact,
                                            BigDecimal quantity,
                                            boolean quantityInconsistent) {
        String sourceCode = Objects.equals(fact.getSystemBatchType(), 5)
                ? OPENING_SOURCE_CODE : HISTORICAL_RETURN_SOURCE_CODE;
        return new PhysicalSource(new FinalSourceKey(BizSourceBillTypeEnum.NONE.getValue(), null,
                "SYSTEM_BATCH_TYPE:" + fact.getSystemBatchType()), sourceCode, null, null, null,
                quantity, null, null, fact.getSystemBatchNo(),
                quantityInconsistent ? "QUANTITY_INCONSISTENT" : NORMAL);
    }

    private PhysicalSource unresolved(OutboundExecutionInventoryRespDto fact,
                                      BigDecimal quantity,
                                      boolean quantityInconsistent,
                                      String status) {
        InboundBillInfoDto bill = fact.getSystemBatchInboundBill();
        Integer type = bill == null ? fact.getSystemBatchType() : bill.getInboundBillType();
        Long id = bill == null ? null : bill.getInboundBillId();
        String code = bill == null ? null : bill.getInboundBillCode();
        return new PhysicalSource(new FinalSourceKey(type, id,
                id == null ? "UNRESOLVED:" + type + ":" + fact.getSystemBatchNo() : null),
                code, null, id, type, quantity,
                null, null, fact.getSystemBatchNo(),
                quantityInconsistent ? status + ":QUANTITY_INCONSISTENT" : status);
    }

    private BigDecimal unitCost(BigDecimal explicitUnitCost, BigDecimal totalCost, BigDecimal inboundQuantity) {
        if (explicitUnitCost != null) {
            return explicitUnitCost;
        }
        if (totalCost == null || inboundQuantity == null || inboundQuantity.signum() <= 0) {
            return null;
        }
        return totalCost.divide(inboundQuantity, 16, RoundingMode.HALF_UP);
    }

    private boolean sameProduct(OutboundExecutionInventoryRespDto fact, Long pdId, Long skuPdId) {
        return Objects.equals(fact.getPdId(), pdId) && Objects.equals(fact.getSkuPdId(), skuPdId);
    }

    private InboundLookup loadInboundLookup(List<OutboundExecutionInventoryRespDto> facts) {
        Map<Integer, Set<Long>> billIds = idsByInboundType(facts, false);
        Map<Integer, Set<Long>> productIds = idsByInboundType(facts, true);
        // 先加载快照型产品行与采购入库单，统一回填产品 ID 后再组装检索表
        List<WmsEntryBase> purchaseBills = listByIds(entryBaseMapper, ids(billIds, 11));
        List<WmsEntryProduct> purchaseProducts = listByIds(entryProductMapper, ids(productIds, 11));
        List<PmProductionEntryProduct> productionProducts = listByIds(productionEntryProductMapper,
                ids(productIds, 108));
        List<PmOutsourcingEntryProduct> outsourcingProducts = listByIds(outsourcingEntryProductMapper,
                ids(productIds, 111));
        fillSnapshotProductIdentity(purchaseProducts, productionProducts, outsourcingProducts);
        return new InboundLookup(
                map(purchaseBills, WmsEntryBase::getEntryId),
                map(purchaseProducts, WmsEntryProduct::getId),
                map(listByIds(productionEntryMapper, ids(billIds, 108)), PmProductionEntry::getEntryId),
                map(productionProducts, PmProductionEntryProduct::getId),
                map(listByIds(outsourcingEntryMapper, ids(billIds, 111)), PmOutsourcingEntry::getEntryId),
                map(outsourcingProducts, PmOutsourcingEntryProduct::getId),
                map(listByIds(otherInOrderMapper, ids(billIds, 14)), WmsOtherInOrder::getOtherId),
                map(listByIds(otherProductMapper, ids(productIds, 14)), WmsOtherInProduct::getId));
    }

    /**
     * 按 SKU 快照回填产品行的产品 ID 与 SKU 产品 ID。
     * 采购、生产、委外入库产品行的 pdId、skuPdId 是快照非表字段，主键查询不会带出；
     * 不回填时来源行产品一致性校验（sameProduct）恒失败，最终来源单据会错误回退成入库单本身。
     *
     * @param groups 待回填的产品行分组
     */
    @SafeVarargs
    private void fillSnapshotProductIdentity(List<? extends BizCommonSkuSnapshotVo>... groups) {
        List<Long> snapshotIds = Arrays.stream(groups)
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .map(BizCommonSkuSnapshotVo::getSkuSnapshotId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(snapshotIds)) {
            return;
        }
        Map<Long, BizProductSkuSnapshot> snapshotById = productSkuSnapshotService.querySkuSnapshotByIds(snapshotIds)
                .stream()
                .collect(Collectors.toMap(BizProductSkuSnapshot::getSkuSnapshotId, Function.identity(),
                        (left, right) -> left));
        for (List<? extends BizCommonSkuSnapshotVo> group : groups) {
            if (group == null) {
                continue;
            }
            for (BizCommonSkuSnapshotVo product : group) {
                BizProductSkuSnapshot snapshot = product.getSkuSnapshotId() == null
                        ? null : snapshotById.get(product.getSkuSnapshotId());
                // 快照缺失时保留空值，由 sameProduct 校验按数据不完整回退处理
                if (snapshot != null) {
                    product.setPdId(snapshot.getPdId());
                    product.setSkuPdId(snapshot.getSkuPdId());
                }
            }
        }
    }

    private Map<Integer, Set<Long>> idsByInboundType(List<OutboundExecutionInventoryRespDto> facts,
                                                     boolean product) {
        Map<Integer, Set<Long>> result = new HashMap<>();
        for (OutboundExecutionInventoryRespDto fact : facts) {
            InboundBillInfoDto bill = fact == null ? null : fact.getSystemBatchInboundBill();
            InboundBillProductInfoDto line = fact == null ? null : fact.getSystemBatchInboundBillProduct();
            Long id = product ? line == null ? null : line.getInboundBillPdId()
                    : bill == null ? null : bill.getInboundBillId();
            if (bill != null && bill.getInboundBillType() != null && id != null) {
                result.computeIfAbsent(bill.getInboundBillType(), key -> new HashSet<>()).add(id);
            }
        }
        return result;
    }

    private Collection<Long> ids(Map<Integer, Set<Long>> ids, Integer type) {
        return ids.getOrDefault(type, Collections.emptySet());
    }

    /**
     * 按主键批量查询，主键集合为空时跳过查询直接返回空列表，
     * 避免 selectByIds 生成 IN () 非法 SQL。
     *
     * @param mapper 目标 Mapper
     * @param ids    主键集合
     * @param <T>    实体类型
     * @return 实体列表，主键集合为空时返回空列表
     */
    private <T> List<T> listByIds(BaseMapper<T> mapper, Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return mapper.selectByIds(ids);
    }

    private <T> Map<Long, T> map(List<T> values, Function<T, Long> idGetter) {
        if (CollUtil.isEmpty(values)) {
            return Collections.emptyMap();
        }
        return values.stream().collect(Collectors.toMap(idGetter, Function.identity(), (left, right) -> left));
    }

    private BigDecimal positive(BigDecimal quantity) {
        return quantity == null || quantity.signum() < 0 ? BigDecimal.ZERO : quantity;
    }

    private void mark(WmsOutboundProductSkuInfoVo sku, String status, String message) {
        sku.setSourceTraceStatus(status);
        sku.setSourceTraceMessage(message);
    }

    private record TraceLineKey(Integer sourceType, Long sourceId, Long sourceLineId,
                                Long executionLineId, Long pdId, Long skuPdId) {
    }

    /**
     * 通用出库来源查询行。
     *
     * @author 杨海生
     * @since 2026-08-21
     * @param sourceLineId 来源单据产品行 ID
     * @param executionLineId 执行单据产品行 ID
     * @param pdId 产品 ID
     * @param skuPdId SKU 产品 ID
     * @return 通用出库来源查询行
     */
    public record TraceLine(Long sourceLineId, Long executionLineId, Long pdId, Long skuPdId) {
        /**
         * 拼接来源行、执行行与产品身份组成的行键。
         *
         * @return 行键字符串
         */
        public String key() {
            return traceLineKey(sourceLineId, executionLineId, pdId, skuPdId);
        }
    }

    /**
     * 通用出库来源查询请求。
     *
     * @author 杨海生
     * @since 2026-08-21
     * @param orgId 组织 ID
     * @param sourceBill 来源单据身份
     * @param executionBill 执行单据身份
     * @param completed 是否已完成实际出库
     * @param lines 查询产品行
     * @return 通用出库来源查询请求
     */
    public record OutboundSourceTraceRequest(Long orgId, BusinessBillInfoDto sourceBill,
                                             ExecutionBillInfoDto executionBill, boolean completed,
                                             List<TraceLine> lines) {
    }

    /**
     * 按来源单据汇总后的物理库存来源。
     *
     * @author 杨海生
     * @since 2026-08-21
     * @param sourceOrderType 最终来源单据类型
     * @param sourceOrderId 最终来源单据 ID
     * @param sourceOrderCode 最终来源单据编号
     * @param sourcePreparedName 最终来源制单人名称
     * @param standardInboundBillId 标准入库单 ID
     * @param quantity 追溯数量
     * @param giveawayQuantity 赠品数量
     * @param entryUnitPrice 加权入库单价
     * @param entryCost 入库成本
     * @param sourceDataStatus 来源数据状态
     * @param standardInboundBillCount 标准入库单数量
     * @param systemBatchCount 系统批次数量
     * @param entryUnitPriceComplete 入库单价是否完整
     * @param entryCostComplete 入库成本是否完整
     * @return 按来源单据汇总后的物理库存来源
     */
    public record OutboundSourceTraceResult(Integer sourceOrderType, Long sourceOrderId,
                                            String sourceOrderCode, String sourcePreparedName,
                                            Long standardInboundBillId, BigDecimal quantity,
                                            BigDecimal giveawayQuantity, BigDecimal entryUnitPrice,
                                            BigDecimal entryCost, String sourceDataStatus,
                                            Integer standardInboundBillCount, Integer systemBatchCount,
                                            boolean entryUnitPriceComplete, boolean entryCostComplete) {
    }

    private record SourceProductKey(Integer type, Long id, Long pdId) {
    }

    private record SourceOrderKey(Integer type, Long id, String code, Long creatorId) {
    }

    /**
     * 溯源目标。
     *
     * @param key          查询主键（占用单据身份域）
     * @param alternateKey 历史直发迁移流水的兼容执行行键，无兼容场景为 null
     * @param sourceLineIds 当前来源行（售后为SPU）及已验证父子关系的售后历史SKU来源行
     * @param querySource  WMS 占用单据身份：销售订单链=销售订单 12/13，售后补发链=售后单 40，
     *                     用于预留/分配/流水的键族匹配
     * @param sourceOrder  展示身份：始终是出库产品行携带的销售订单域，与查询身份仅售后链不同
     * @param product      出库单产品视图
     * @param sku          出库单产品 SKU 视图
     * @param queryable    源行与执行行锚齐备、可发起 WMS 查询
     */
    private record TraceTarget(TraceLineKey key, TraceLineKey alternateKey, List<Long> sourceLineIds,
                               SourceOrderKey querySource,
                               SourceOrderKey sourceOrder,
                               WmsOutboundProductVo product, WmsOutboundProductSkuInfoVo sku,
                               boolean queryable) {
    }

    private record FinalSourceKey(Integer type, Long id, String fallbackKey) {
    }

    private record ResolvedSource(FinalSourceKey sourceKey, String sourceCode, String sourcePreparedName,
                                  Long standardInboundId, BigDecimal entryUnitPrice, BigDecimal entryUnitCost,
                                  InboundBillInfoDto inboundBill) {
    }

    private record PhysicalSource(FinalSourceKey sourceKey, String sourceCode, String sourcePreparedName,
                                  Long standardInboundId, Integer standardInboundType,
                                  BigDecimal quantity, BigDecimal entryUnitPrice,
                                  BigDecimal entryUnitCost, String systemBatchNo, String status) {
    }

    private record InboundLookup(Map<Long, WmsEntryBase> purchaseBills,
                                 Map<Long, WmsEntryProduct> purchaseProducts,
                                 Map<Long, PmProductionEntry> productionBills,
                                 Map<Long, PmProductionEntryProduct> productionProducts,
                                 Map<Long, PmOutsourcingEntry> outsourcingBills,
                                 Map<Long, PmOutsourcingEntryProduct> outsourcingProducts,
                                 Map<Long, WmsOtherInOrder> otherBills,
                                 Map<Long, WmsOtherInProduct> otherProducts) {
    }

    private static final class SourceAccumulator {
        private final PhysicalSource first;
        private final Set<String> standardInboundBills = new HashSet<>();
        private final Set<String> systemBatches = new HashSet<>();
        private BigDecimal quantity = BigDecimal.ZERO;
        private BigDecimal giftQuantity = BigDecimal.ZERO;
        private BigDecimal priceNumerator = BigDecimal.ZERO;
        private BigDecimal cost = BigDecimal.ZERO;
        private boolean anyPrice;
        private boolean anyCost;
        private boolean priceComplete = true;
        private boolean costComplete = true;
        private boolean sourceComplete = true;

        private SourceAccumulator(PhysicalSource first) {
            this.first = first;
        }

        private void add(PhysicalSource source) {
            quantity = quantity.add(source.quantity());
            if (source.entryUnitPrice() == null) {
                priceComplete = false;
            } else {
                anyPrice = true;
                priceNumerator = priceNumerator.add(source.entryUnitPrice().multiply(source.quantity()));
            }
            if (source.entryUnitCost() == null) {
                costComplete = false;
            } else {
                anyCost = true;
                cost = cost.add(source.entryUnitCost().multiply(source.quantity()));
            }
            if (!NORMAL.equals(source.status())) {
                sourceComplete = false;
            }
            if (source.standardInboundType() != null && source.standardInboundId() != null) {
                standardInboundBills.add(source.standardInboundType() + ":" + source.standardInboundId());
            }
            if (source.systemBatchNo() != null) {
                systemBatches.add(source.systemBatchNo());
            }
        }

        private WmsOutboundSaleSupplyInfoVo toVo(TraceTarget target) {
            WmsOutboundSaleSupplyInfoVo vo = new WmsOutboundSaleSupplyInfoVo();
            vo.setSaleOrderId(target.sourceOrder().id());
            vo.setSaleOrderCode(target.sourceOrder().code());
            vo.setSaleOrderType(target.sourceOrder().type());
            vo.setSalePreparedName(target.product().getSalePreparedName());
            vo.setSkuPdId(target.sku().getSkuPdId());
            // 类型列统一回传单据类型枚举（采购来源即采购订单 3），与前端弹窗单据类型文案映射保持一致
            vo.setSupplyOrderType(first.sourceKey().type());
            vo.setSupplyOrderId(first.sourceKey().id());
            vo.setSupplyOrderCode(first.sourceCode());
            vo.setSupplyPreparedName(first.sourcePreparedName());
            vo.setEntryId(standardInboundBills.size() == 1 ? first.standardInboundId() : null);
            vo.setOrderCount(target.product().getOrderNum());
            vo.setOutboundCount(quantity);
            vo.setGiveawayQuantity(giftQuantity);
            vo.setEntryUnitPrice(anyPrice && quantity.signum() > 0
                    ? DecimalFormatUtil.settingAmountFormat(priceNumerator.divide(quantity, 16, RoundingMode.HALF_UP))
                    : null);
            vo.setEntryCost(anyCost ? DecimalFormatUtil.settingAmountFormat(cost) : null);
            vo.setEntryUnitPriceComplete(priceComplete);
            vo.setEntryCostComplete(costComplete);
            vo.setStandardInboundBillCount(standardInboundBills.size());
            vo.setSystemBatchCount(systemBatches.size());
            vo.setSourceDataStatus(sourceComplete && priceComplete && costComplete ? NORMAL : DATA_INCOMPLETE);
            return vo;
        }

        private OutboundSourceTraceResult toResult() {
            boolean complete = sourceComplete && priceComplete && costComplete;
            return new OutboundSourceTraceResult(first.sourceKey().type(), first.sourceKey().id(),
                    first.sourceCode(), first.sourcePreparedName(),
                    standardInboundBills.size() == 1 ? first.standardInboundId() : null, quantity, giftQuantity,
                    anyPrice && quantity.signum() > 0
                            ? DecimalFormatUtil.settingAmountFormat(priceNumerator.divide(quantity, 16, RoundingMode.HALF_UP))
                            : null,
                    anyCost ? DecimalFormatUtil.settingAmountFormat(cost) : null,
                    complete ? NORMAL : DATA_INCOMPLETE, standardInboundBills.size(), systemBatches.size(),
                    priceComplete, costComplete);
        }
    }
}
