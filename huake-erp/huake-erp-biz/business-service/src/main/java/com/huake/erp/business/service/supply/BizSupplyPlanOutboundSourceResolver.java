package com.huake.erp.business.service.supply;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.dao.BizPurchaseOrderBaseMapper;
import com.huake.erp.business.dao.BizSupplyPlanMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.pm.dao.PmOutsourcingEntryMapper;
import com.huake.erp.pm.dao.PmOutsourcingOrderMapper;
import com.huake.erp.pm.dao.PmProductionEntryMapper;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.InvoiceOutboundSourceRespDto;
import com.huake.erp.wms.api.dto.NodeBillInfoDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.dao.WmsEntryBaseMapper;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 出运计划单出库量的供货计划单归属解析。
 *
 * <p>库存服务拆分后，出库归属不再直查库存流水表：先由库存微服务按出运计划单回溯出库实际
 * 消耗的入库源单，再在 ERP 业务库沿入库单、业务订单定位供货计划单。</p>
 *
 * <p>采购入库单要求来源为采购订单、委外入库单要求委外订单来源为供货计划单；生产订单没有
 * 源单类型字段，按入库源链反查供货计划单并限定未删除，与拆分前的归属口径一致。</p>
 *
 * @author 杨海生
 * @since 2026-11-12
 */
@Slf4j
@Component
public class BizSupplyPlanOutboundSourceResolver {

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private WmsEntryBaseMapper wmsEntryBaseMapper;
    @Resource
    private BizPurchaseOrderBaseMapper bizPurchaseOrderBaseMapper;
    @Resource
    private PmProductionEntryMapper pmProductionEntryMapper;
    @Resource
    private BizProductionOrderBaseMapper bizProductionOrderBaseMapper;
    @Resource
    private BizSupplyPlanMapper bizSupplyPlanMapper;
    @Resource
    private PmOutsourcingEntryMapper pmOutsourcingEntryMapper;
    @Resource
    private PmOutsourcingOrderMapper pmOutsourcingOrderMapper;

    /**
     * 解析出运计划单出库量可归属的供货计划单。
     *
     * @param orgId     业务组织 ID
     * @param invoiceId 出运计划单 ID
     * @return skuPdId 与可归属供货计划单 ID 集合，无源链时返回空映射
     */
    public Map<Long, Set<Long>> resolve(Long orgId, Long invoiceId) {
        if (Objects.isNull(invoiceId)) {
            return Collections.emptyMap();
        }
        List<InvoiceOutboundSourceRespDto> chainList =
                wmsInvRemoteQueryService.invoiceOutboundSourceBatchQuery(orgId, List.of(invoiceId));
        if (CollUtil.isEmpty(chainList)) {
            log.info("供货计划单出库归属：库存微服务未返回出库源链，orgId={}，invoiceId={}", orgId, invoiceId);
            return Collections.emptyMap();
        }
        Map<Long, Set<Long>> skuByPurchaseEntry =
                groupSkuByEntry(chainList, BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
        Map<Long, Set<Long>> skuByProductionEntry =
                groupSkuByEntry(chainList, BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue());
        Map<Long, Set<Long>> skuByOutsourcingEntry =
                groupSkuByEntry(chainList, BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue());
        Map<Long, Set<Long>> result = new HashMap<>();
        appendSkuPlan(result, skuByPurchaseEntry, purchasePlanIdByEntry(skuByPurchaseEntry.keySet()));
        appendSkuPlan(result, skuByProductionEntry, productionPlanIdByEntry(skuByProductionEntry.keySet()));
        appendSkuPlan(result, skuByOutsourcingEntry, outsourcingPlanIdByEntry(skuByOutsourcingEntry.keySet()));
        return result;
    }

    /**
     * 按本张出库单的供货计划占用节点定位归属，缺少该节点时回溯实际入库来源。
     *
     * @param facts 本张出库单未被冲销的出库明细及数量
     * @return 每条出库明细对应的供货计划；公共库存无来源计划时不返回对应关系
     */
    public Map<OutboundExecutionInventoryRespDto, Long> resolveFacts(List<OutboundExecutionInventoryRespDto> facts) {
        // 1. 优先取 WMS 记录的供货计划占用节点。
        Map<OutboundExecutionInventoryRespDto, Long> result = new HashMap<>();
        for (OutboundExecutionInventoryRespDto fact : facts) {
            NodeBillInfoDto node = fact.getNodeBill();
            if (node != null && Objects.equals(node.getNodeBillType(), BizSourceBillTypeEnum.SUPPLY_PLAN.getValue())
                    && JHLongUtil.isNotNullOrZero(node.getNodeBillId())) {
                result.put(fact, node.getNodeBillId());
            }
        }
        // 2. 批量回溯未返回有效供货占用节点的明细。
        Map<Integer, Set<Long>> entries = facts.stream().filter(fact -> !result.containsKey(fact))
                .map(OutboundExecutionInventoryRespDto::getSystemBatchInboundBill)
                .filter(bill -> bill != null && bill.getInboundBillType() != null && JHLongUtil.isNotNullOrZero(bill.getInboundBillId()))
                .collect(Collectors.groupingBy(bill -> bill.getInboundBillType(),
                        Collectors.mapping(bill -> bill.getInboundBillId(), Collectors.toSet())));
        Map<Integer, Map<Long, Long>> plans = new HashMap<>();
        int purchase = BizSourceBillTypeEnum.ENTRY_SHEET.getValue();
        int production = BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue();
        int outsourcing = BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue();
        plans.put(purchase, purchasePlanIdByEntry(entries.getOrDefault(purchase, Set.of())));
        plans.put(production, productionPlanIdByEntry(entries.getOrDefault(production, Set.of())));
        plans.put(outsourcing, outsourcingPlanIdByEntry(entries.getOrDefault(outsourcing, Set.of())));
        for (OutboundExecutionInventoryRespDto fact : facts) {
            if (!result.containsKey(fact) && fact.getSystemBatchInboundBill() != null
                    && fact.getSystemBatchInboundBill().getInboundBillType() != null
                    && JHLongUtil.isNotNullOrZero(fact.getSystemBatchInboundBill().getInboundBillId())) {
                Long planId = plans.getOrDefault(fact.getSystemBatchInboundBill().getInboundBillType(), Map.of())
                        .get(fact.getSystemBatchInboundBill().getInboundBillId());
                if (planId != null) {
                    result.put(fact, planId);
                }
            }
        }
        log.debug("本张出库单对应的供货计划查询完成，factCount={}，matchedCount={}", facts.size(), result.size());
        return result;
    }

    /**
     * 按销售订单与出库单归集各供货计划实际消耗量。
     *
     * @param orgId 业务组织 ID
     * @param saleType 销售单据类型
     * @param saleId 销售订单 ID
     * @param outboundId 本次出库单 ID
     * @return SKU 与备货方式对应的供货计划实际出库量
     */
    public Map<String, Map<Long, BigDecimal>> resolveOutboundFacts(
            Long orgId, Integer saleType, Long saleId, Long outboundId) {
        // 1. 限定销售订单和出库单，避免纳入同根出运的其他出库。
        if (!JHLongUtil.isNotNullOrZero(orgId) || saleType == null
                || !JHLongUtil.isNotNullOrZero(saleId) || !JHLongUtil.isNotNullOrZero(outboundId)) {
            return Collections.emptyMap();
        }
        BusinessBillInfoDto source = new BusinessBillInfoDto();
        source.setBusinessBillType(saleType);
        source.setBusinessBillId(saleId);
        ExecutionBillInfoDto execution = new ExecutionBillInfoDto();
        execution.setExecutionBillType(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue());
        execution.setExecutionBillId(outboundId);
        OutboundExecutionInventoryBatchQueryReqDto request = new OutboundExecutionInventoryBatchQueryReqDto();
        request.setOrgId(orgId);
        request.setSourceBills(List.of(source));
        request.setExecutionBill(execution);
        request.setIncludeClosed(true);
        List<OutboundExecutionInventoryRespDto> facts =
                wmsInvRemoteQueryService.outboundExecutionInventoryBatchQuery(request);
        if (CollUtil.isEmpty(facts)) {
            return Collections.emptyMap();
        }

        // 2. 按 SKU、备货方式及供货计划合计有效出库量。
        List<OutboundExecutionInventoryRespDto> effectiveFacts = facts.stream()
                .filter(fact -> fact.getOutboundQty() != null && fact.getOutboundQty().signum() > 0
                        && JHLongUtil.isNotNullOrZero(fact.getSkuPdId()))
                .toList();
        Map<String, Map<Long, BigDecimal>> result = new HashMap<>();
        resolveFacts(effectiveFacts).forEach((fact, planId) -> {
            String skuStockUpKey = fact.getSkuPdId() + ":" + fact.getStockUpType();
            result.computeIfAbsent(skuStockUpKey, ignored -> new HashMap<>())
                    .merge(planId, fact.getOutboundQty(), BigDecimal::add);
        });
        log.debug("合并销售出运供货计划用量查询完成，outboundId={}，saleId={}，skuCount={}", outboundId, saleId, result.size());
        return result;
    }

    /**
     * 按入库源单据类型归集 skuPdId。
     *
     * @param chainList     出库源链
     * @param sourceOrderType 入库源单据类型
     * @return 入库单 ID 与消耗该入库单的 skuPdId 集合
     */
    private Map<Long, Set<Long>> groupSkuByEntry(List<InvoiceOutboundSourceRespDto> chainList,
                                                 Integer sourceOrderType) {
        Map<Long, Set<Long>> result = new HashMap<>();
        for (InvoiceOutboundSourceRespDto chain : chainList) {
            if (!Objects.equals(sourceOrderType, chain.getSourceOrderType())
                    || Objects.isNull(chain.getSourceOrderId()) || Objects.isNull(chain.getSkuPdId())) {
                continue;
            }
            result.computeIfAbsent(chain.getSourceOrderId(), ignored -> new HashSet<>()).add(chain.getSkuPdId());
        }
        return result;
    }

    private void appendSkuPlan(Map<Long, Set<Long>> result, Map<Long, Set<Long>> skuByEntry,
                               Map<Long, Long> planIdByEntry) {
        skuByEntry.forEach((entryId, skuPdIds) -> {
            Long supplyPlanId = planIdByEntry.get(entryId);
            if (Objects.isNull(supplyPlanId)) {
                return;
            }
            skuPdIds.forEach(skuPdId ->
                    result.computeIfAbsent(skuPdId, ignored -> new HashSet<>()).add(supplyPlanId));
        });
    }

    private Map<Long, Long> purchasePlanIdByEntry(Collection<Long> entryIds) {
        if (CollUtil.isEmpty(entryIds)) {
            return Collections.emptyMap();
        }
        List<WmsEntryBase> entries = listByIds(wmsEntryBaseMapper, entryIds).stream()
                .filter(entry -> Objects.equals(entry.getSourceBillType(),
                        BizSourceBillTypeEnum.PURCHASE_ORDER.getValue()))
                .toList();
        Map<Long, BizPurchaseOrderBase> orderMap = map(listByIds(bizPurchaseOrderBaseMapper,
                entries.stream().map(WmsEntryBase::getSourceBillId).filter(Objects::nonNull).distinct()
                        .collect(Collectors.toList())), BizPurchaseOrderBase::getOrderId);
        Map<Long, Long> planIdByEntry = new HashMap<>();
        for (WmsEntryBase entry : entries) {
            BizPurchaseOrderBase order = orderMap.get(entry.getSourceBillId());
            if (Objects.nonNull(order) && isSupplyPlanSource(order.getSourceOrderType(), order.getSourceOrderId())) {
                planIdByEntry.put(entry.getEntryId(), order.getSourceOrderId());
            }
        }
        return planIdByEntry;
    }

    private Map<Long, Long> productionPlanIdByEntry(Collection<Long> entryIds) {
        if (CollUtil.isEmpty(entryIds)) {
            return Collections.emptyMap();
        }
        List<PmProductionEntry> entries = listByIds(pmProductionEntryMapper, entryIds);
        Map<Long, BizProductionOrderBase> orderMap = map(listByIds(bizProductionOrderBaseMapper,
                entries.stream().map(PmProductionEntry::getSourceBillId).filter(Objects::nonNull).distinct()
                        .collect(Collectors.toList())), BizProductionOrderBase::getId);
        Set<Long> existingPlanIds = listByIds(bizSupplyPlanMapper, orderMap.values().stream()
                        .map(BizProductionOrderBase::getSourceOrderId).filter(Objects::nonNull).distinct()
                        .collect(Collectors.toList())).stream()
                .filter(plan -> Objects.equals(plan.getDeleteFlag(), 0))
                .map(BizSupplyPlanBase::getId).collect(Collectors.toSet());
        Map<Long, Long> planIdByEntry = new HashMap<>();
        for (PmProductionEntry entry : entries) {
            BizProductionOrderBase order = orderMap.get(entry.getSourceBillId());
            Long supplyPlanId = Objects.isNull(order) ? null : order.getSourceOrderId();
            if (Objects.nonNull(supplyPlanId) && existingPlanIds.contains(supplyPlanId)) {
                planIdByEntry.put(entry.getEntryId(), supplyPlanId);
            }
        }
        return planIdByEntry;
    }

    private Map<Long, Long> outsourcingPlanIdByEntry(Collection<Long> entryIds) {
        if (CollUtil.isEmpty(entryIds)) {
            return Collections.emptyMap();
        }
        List<PmOutsourcingEntry> entries = listByIds(pmOutsourcingEntryMapper, entryIds);
        Map<Long, PmOutsourcingOrder> orderMap = map(listByIds(pmOutsourcingOrderMapper,
                entries.stream().map(PmOutsourcingEntry::getSourceBillId).filter(Objects::nonNull).distinct()
                        .collect(Collectors.toList())), PmOutsourcingOrder::getOrderId);
        Map<Long, Long> planIdByEntry = new HashMap<>();
        for (PmOutsourcingEntry entry : entries) {
            PmOutsourcingOrder order = orderMap.get(entry.getSourceBillId());
            if (Objects.nonNull(order)
                    && isSupplyPlanSource(order.getSourceOrderType(), order.getSourceOrderId())) {
                planIdByEntry.put(entry.getEntryId(), order.getSourceOrderId());
            }
        }
        return planIdByEntry;
    }

    private boolean isSupplyPlanSource(Integer sourceOrderType, Long sourceOrderId) {
        return Objects.equals(sourceOrderType, BizSourceBillTypeEnum.SUPPLY_PLAN.getValue())
                && Objects.nonNull(sourceOrderId);
    }

    /**
     * 按主键批量查询，主键集合为空时跳过查询，避免生成 IN () 非法 SQL。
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
}
