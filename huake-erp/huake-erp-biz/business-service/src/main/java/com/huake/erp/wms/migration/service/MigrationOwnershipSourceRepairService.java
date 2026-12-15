package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchReqDto;
import com.huake.erp.wms.migration.dao.MigrationCostRepairTaskMapper;
import com.huake.erp.wms.migration.dao.MigrationOwnershipSourceRepairMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.huake.erp.wms.migration.model.DocumentRepairData.id;

/**
 * 按原 IBD 标记核实专项身份；不按现存需求或入库先后重新分配归属数量。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MigrationOwnershipSourceRepairService {
    private final MigrationOwnershipSourceRepairMapper mapper;
    @Resource
    private MigrationCostRepairTaskMapper costRepairMapper;

    /**
     * 一次批量解析来源，原样保留 WMS 上下文并附来源裁定及所有原始候选。
     *
     * @param request        内部租户组织范围，由全库调度逐组织生成
     * @param receiptOrigins 本页全部映射上下文，实收与有效原 IBD 分别最多1000个，不截断多候选
     * @return 含 originStatus（0已证、1缺失、2歧义、3冲突、4非法标记）的逐对象结果
     */
    public List<Map<String, Object>> resolve(InventoryRepairBatchReqDto request,
                                             List<Map<String, Object>> receiptOrigins) {
        // 1. 全库入口内部仍逐组织隔离，有界加载原 IBD，禁止跨组织串补。
        if (receiptOrigins == null || receiptOrigins.isEmpty()) {
            return List.of();
        }
        if (request == null || !JHLongUtil.isNotNullOrZero(request.getTenantId()) || request.getTenantId() < 0
                || !JHLongUtil.isNotNullOrZero(request.getOrgId()) || request.getOrgId() < 0) {
            throw new IllegalArgumentException("OWNERSHIP_ORIGIN_SCOPE_INVALID");
        }
        List<Long> ids = receiptOrigins.stream().map(row -> id(row, "legacyIbdId"))
                .filter(value -> JHLongUtil.isNotNullOrZero(value) && value > 0).distinct().toList();
        long receiptCount = receiptOrigins.stream().map(row -> id(row, "targetId")).distinct().count();
        if (ids.size() > 1000 || receiptCount > 1000) {
            throw new IllegalArgumentException("OWNERSHIP_ORIGIN_SCOPE_INVALID");
        }
        Map<Long, List<Map<String, Object>>> sources = ids.isEmpty() ? Map.of()
                : mapper.sources(request, ids).stream().collect(Collectors.groupingBy(row -> id(row, "ibdId")));
        // 2. 按原始标记裁定身份，不更改原实收、数量、状态及任何业务数据。
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> origin : receiptOrigins) {
            Long ibdId = id(origin, "legacyIbdId");
            List<Map<String, Object>> candidates = JHLongUtil.isNotNullOrZero(ibdId)
                    ? sources.getOrDefault(ibdId, List.of()) : List.of();
            result.add(resolveOne(request, origin, candidates));
        }
        attachReceiptCosts(request, result);
        log.info("原IBD归属只读取证完成 tenantId={} orgId={} receipts={} ibds={}",
                request.getTenantId(), request.getOrgId(), result.size(), ids.size());
        return result;
    }

    /**
     * 仅为带直接冲销的归属组附加成本事实；全部数据库访问在循环外批量完成。
     */
    private void attachReceiptCosts(InventoryRepairBatchReqDto request, List<Map<String, Object>> origins) {
        Map<Long, List<Long>> related = new LinkedHashMap<>();
        for (Map<String, Object> origin : origins) {
            JSONObject context = JSON.parseObject(JSON.toJSONString(origin));
            if (context.getJSONArray("receiptReversals") == null || context.getJSONArray("receiptReversals").isEmpty()) {
                continue;
            }
            List<Long> movements = new ArrayList<>();
            movements.add(id(origin, "receiptMovementDetailId"));
            context.getJSONArray("receiptReversals").toJavaList(JSONObject.class)
                    .forEach(row -> movements.add(row.getLong("id")));
            if (movements.stream().anyMatch(value -> !JHLongUtil.isNotNullOrZero(value) || value < 0)) {
                throw new IllegalArgumentException("OWNERSHIP_ORIGIN_SCOPE_INVALID");
            }
            related.put(id(origin, "targetId"), movements.stream().distinct().toList());
        }
        List<Long> ids = related.values().stream().flatMap(List::stream).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        if (ids.size() > 2000) {
            throw new IllegalArgumentException("OWNERSHIP_ORIGIN_SCOPE_INVALID");
        }
        List<Map<String, Object>> costs = mapper.receiptCosts(request, ids);
        List<Map<String, Object>> layers = mapper.receiptLayers(request, ids);
        // 公共历史冲销可消费其他实收的成本层；提供原封存及真实切片来源，不改写成本金额。
        Map<String, List<Long>> sliceSourcesByPayload = new LinkedHashMap<>();
        List<Long> sliceIds = receiptSliceIds(costs, sliceSourcesByPayload);
        List<Map<String, Object>> sliceSources = sliceIds.isEmpty() ? List.of() : mapper.receiptSliceSources(request, sliceIds);
        List<Long> costIds = Stream.concat(costs.stream(), sliceSources.stream())
                .map(row -> id(row, "id")).distinct().toList();
        InventoryRepairTask task = new InventoryRepairTask();
        task.setTenantId(request.getTenantId());
        task.setOrgId(request.getOrgId());
        List<Map<String, Object>> frozen = costIds.isEmpty() ? List.of() : costRepairMapper.valuationFrozenResults(task, costIds);
        Map<Long, List<Integer>> costPositions = evidencePositions(costs, row -> id(row, "movementDetailId"));
        Map<Long, List<Integer>> sourcePositions = evidencePositions(sliceSources, row -> id(row, "id"));
        Map<Long, List<Integer>> frozenPositions = evidencePositions(frozen, row -> id(row, "settlementId"));
        Map<Object, List<Integer>> layerPositions = evidencePositions(layers, row -> row.get("sourceKey"));
        for (Map<String, Object> origin : origins) {
            List<Long> movements = related.getOrDefault(id(origin, "targetId"), List.of());
            List<Map<String, Object>> receiptCosts = evidenceRows(costs, costPositions, movements);
            origin.put("receiptCostSettlements", receiptCosts);
            List<Long> sourceIds = receiptSliceIds(receiptCosts, sliceSourcesByPayload);
            origin.put("receiptCostSliceSources", evidenceRows(sliceSources, sourcePositions, sourceIds));
            List<Long> proofIds = new ArrayList<>(sourceIds);
            receiptCosts.forEach(row -> proofIds.add(id(row, "id")));
            origin.put("receiptCostFrozenResults", evidenceRows(frozen, frozenPositions, proofIds));
            String sourceKey = "MIG-COST-" + id(origin, "receiptMovementDetailId");
            origin.put("receiptCostLayers", evidenceRows(layers, layerPositions, List.of(sourceKey)));
        }
    }

    /**
     * 保留原切片载荷，批量读取只去重查询主键；非法载荷留给WMS缺证诊断。
     */
    private List<Long> receiptSliceIds(List<Map<String, Object>> costs, Map<String, List<Long>> sliceSourcesByPayload) {
        List<Long> ids = new ArrayList<>();
        for (Map<String, Object> cost : costs) {
            String text = new JSONObject(cost).getString("payload");
            ids.addAll(sliceSourcesByPayload.computeIfAbsent(text, this::parseReceiptSliceIds));
        }
        return ids.stream().distinct().toList();
    }

    /**
     * 原载荷仅在一次来源读取内解析；保留非法载荷和重复来源的原处理方式。
     */
    private List<Long> parseReceiptSliceIds(String text) {
        if (!JSON.isValidObject(text)) {
            return List.of();
        }
        JSONObject payload = JSON.parseObject(text);
        return payload.getJSONArray("fifoLayers") == null ? List.of()
                : payload.getJSONArray("fifoLayers").toJavaList(JSONObject.class).stream()
                .map(slice -> slice.getLong("layerSettlementId")).filter(Objects::nonNull).toList();
    }

    /**
     * 索引保存全部原位置，不合并相同身份的来源事实。
     */
    private <T> Map<T, List<Integer>> evidencePositions(List<Map<String, Object>> rows, Function<Map<String, Object>, T> key) {
        Map<T, List<Integer>> positions = new LinkedHashMap<>();
        for (int position = 0; position < rows.size(); position++) {
            positions.computeIfAbsent(key.apply(rows.get(position)), ignored -> new ArrayList<>()).add(position);
        }
        return positions;
    }

    /**
     * 多键命中按原序取证；只去重同一位置，保留原列表的真实重复行。
     */
    private <T> List<Map<String, Object>> evidenceRows(List<Map<String, Object>> rows, Map<T, List<Integer>> positions,
                                                       List<T> keys) {
        BitSet selected = new BitSet(rows.size());
        for (T key : keys) {
            positions.getOrDefault(key, List.of()).forEach(selected::set);
        }
        return selected.stream().mapToObj(rows::get).toList();
    }

    private Map<String, Object> resolveOne(InventoryRepairBatchReqDto request, Map<String, Object> origin,
                                           List<Map<String, Object>> candidates) {
        Map<String, Object> result = new LinkedHashMap<>(origin);
        result.put("originCandidates", candidates);
        if (candidates.isEmpty()) {
            return status(result, 1, "OWNERSHIP_IBD_MISSING");
        }
        for (Map<String, Object> candidate : candidates) {
            if (!identityMatches(request, origin, candidate)) {
                return status(result, 3, "OWNERSHIP_IBD_IDENTITY_CONFLICT");
            }
        }
        List<Object> markers = candidates.stream().map(row -> row.get("saleOrderCode")).distinct().toList();
        if (markers.size() != 1) {
            return status(result, 2, "OWNERSHIP_IBD_MARKER_AMBIGUOUS");
        }
        Object marker = markers.get(0);
        result.put("saleOrderCode", marker);
        if (Objects.equals(marker, "—")) {
            // 只有原 IBD 明确的公共标记才归公共，不能因订单解析失败降级。
            for (String field : List.of("costScopeType", "orderType", "orderId", "orderLineId", "stockUpType")) {
                result.put(field, 0L);
            }
            return status(result, 0, "OWNERSHIP_ORIGIN_PUBLIC_PROVEN");
        }
        if (marker == null || marker.toString().isBlank()) {
            return status(result, 1, "OWNERSHIP_IBD_MARKER_MISSING");
        }
        return dedicated(result, candidates);
    }

    private Map<String, Object> dedicated(Map<String, Object> result, List<Map<String, Object>> candidates) {
        List<Map<String, Object>> orders = candidates.stream()
                .filter(row -> JHLongUtil.isNotNullOrZero(id(row, "orderId"))).toList();
        if (orders.isEmpty()) {
            return status(result, 4, "OWNERSHIP_IBD_MARKER_UNRESOLVED");
        }
        long orderCount = orders.stream().map(row -> row.get("orderType") + ":" + row.get("orderId")).distinct().count();
        if (orderCount != 1) {
            return status(result, 2, "OWNERSHIP_SOURCE_ORDER_AMBIGUOUS");
        }
        List<Map<String, Object>> lines = orders.stream()
                .filter(row -> JHLongUtil.isNotNullOrZero(id(row, "legacyOrderLineId"))).toList();
        if (lines.isEmpty()) {
            return status(result, 1, "OWNERSHIP_SOURCE_ORDER_LINE_MISSING");
        }
        if (lines.stream().map(row -> id(row, "legacyOrderLineId")).distinct().count() != 1) {
            return status(result, 2, "OWNERSHIP_SOURCE_ORDER_LINE_AMBIGUOUS");
        }
        List<Long> inboundTypes = candidates.stream().map(row -> id(row, "sourceBillType")).distinct().toList();
        if (inboundTypes.size() != 1 || !JHLongUtil.isNotNullOrZero(inboundTypes.get(0))) {
            return status(result, 1, "OWNERSHIP_INBOUND_SOURCE_MISSING");
        }
        int stockUpType = switch (inboundTypes.get(0).intValue()) {
            case 11 -> 1;
            case 12, 108 -> 2;
            case 111 -> 5;
            default -> -1;
        };
        if (stockUpType < 0) {
            return status(result, 1, "OWNERSHIP_INBOUND_SOURCE_UNSUPPORTED");
        }
        Map<String, Object> line = lines.get(0);
        result.put("costScopeType", 1);
        result.put("orderType", line.get("orderType"));
        result.put("orderId", id(line, "orderId"));
        // 售后保留迁移原SKU行；赠品保留赠品本单产品行，父销售只是源头，不替换业务归属。
        result.put("orderLineId", id(line, "legacyOrderLineId"));
        result.put("stockUpType", stockUpType);
        return status(result, 0, "OWNERSHIP_ORIGIN_DEDICATED_PROVEN");
    }

    private boolean identityMatches(InventoryRepairBatchReqDto request, Map<String, Object> origin,
                                    Map<String, Object> candidate) {
        if (!Objects.equals(request.getTenantId(), id(candidate, "tenantId"))
                || !Objects.equals(request.getOrgId(), id(candidate, "orgId"))) {
            return false;
        }
        for (String field : List.of("tenantId", "orgId", "pdId", "skuPdId")) {
            if (!JHLongUtil.isNotNullOrZero(id(origin, field)) || !Objects.equals(id(origin, field), id(candidate, field))) {
                return false;
            }
        }
        return true;
    }

    private Map<String, Object> status(Map<String, Object> result, int value, String code) {
        result.put("originStatus", value);
        result.put("originCode", code);
        return result;
    }
}
