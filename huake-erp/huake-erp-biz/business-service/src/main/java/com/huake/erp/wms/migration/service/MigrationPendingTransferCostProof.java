package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 证明同组织同仓别的公共调拨仍完整在途，保持在线不结转成本的业务语义。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Slf4j
@Service
public class MigrationPendingTransferCostProof {

    /**
     * 仅返回原单、真实调出及未收在途均唯一对应的出库；缺证不推断已收或成本为零。
     *
     * @param group 同一时点的完整组及ERP调拨、WMS在途证据
     * @return 成本中性的真实出库身份，供调用方覆盖非销售事件及核对归属需求
     */
    public List<JSONObject> neutralOutbounds(JSONObject group) {
        log.debug("开始核实未收调拨成本中性证据 target={}", group.get("targetId"));
        List<String> datasets = List.of("pendingTransfers", "transferTransits", "origins", "outbounds",
                "ownerships", "ownershipChanges", "settlements", "costReferences", "transferPairs");
        if (datasets.stream().anyMatch(field -> group.getJSONArray(field) == null)) {
            return List.of();
        }
        // 1. 不合并重复候选；即使内容相同，重复映射或多条原单也不能证明唯一来源。
        Map<Long, List<JSONObject>> candidates = rows(group, "pendingTransfers").stream()
                .filter(row -> row.getLongValue("obdId") > 0)
                .collect(Collectors.groupingBy(row -> row.getLong("obdId")));
        List<JSONObject> proven = new ArrayList<>();
        for (List<JSONObject> values : candidates.values()) {
            if (values.size() != 1 || !legacyPending(group, values.get(0))) {
                continue;
            }
            JSONObject source = values.get(0);
            JSONObject outbound = unique(rows(group, "outbounds"), row ->
                    "wms_inv_obd_record".equals(row.getString("sourceTable"))
                            && same(row.get("sourcePrimaryKey"), source.get("obdId")));
            if (outbound == null || !physicalOutbound(group, source, outbound)) {
                continue;
            }
            JSONObject transit = unique(rows(group, "transferTransits"), row ->
                    same(row.get("billId"), source.get("outboundBillId"))
                            && same(row.get("lineId"), source.get("outboundLineId")));
            if (transit == null || !unreceivedTransit(group, source, outbound, transit)) {
                continue;
            }
            // 2. 调拨只覆盖非结转事实，不消费成本层、不生成金额，也不重发调拨业务。
            JSONObject result = new JSONObject(source);
            result.put("outboundId", outbound.get("outboundId"));
            result.put("movementDetailId", outbound.get("movementDetailId"));
            result.put("sourceOwnershipId", outbound.get("ownershipId"));
            result.put("sourceReceiptMovementDetailId", outbound.get("receiptMovementDetailId"));
            result.put("migrationBatchId", outbound.get("migrationBatchId"));
            result.put("transitId", transit.get("transitId"));
            proven.add(result);
        }
        log.debug("未收调拨成本中性核实 target={} proven={}", group.get("targetId"), proven.size());
        return proven;
    }

    private boolean legacyPending(JSONObject group, JSONObject source) {
        return identity(group, source) && same(source.get("outboundStatus"), 3)
                && same(source.get("outboundDeleteFlag"), 0) && same(source.get("inboundDeleteFlag"), 0)
                && same(source.get("inboundStatus"), 1) && same(source.get("outboundRecordStatus"), 0)
                && source.get("outboundRushBackTime") == null && source.get("inboundIbdId") == null
                && same(source.get("inboundSourceBillId"), source.get("outboundBillId"))
                && source.getLongValue("inboundBillId") > 0 && source.getLongValue("outboundLineId") > 0
                && same(source.get("sourceWarehouseId"), source.get("outboundWarehouseId"))
                && same(source.get("warehouseType"), source.get("destinationWarehouseType"))
                && same(source.get("sourceWarehouseDeleteFlag"), 0) && same(source.get("destinationWarehouseDeleteFlag"), 0)
                && source.getBigDecimal("quantity") != null && source.getBigDecimal("quantity").signum() > 0
                && same(source.get("quantity"), source.get("outboundLineQuantity"))
                && source.getDate("outboundAt") != null
                && (source.get("inboundLineId") == null || same(source.get("sourceDetailId"), source.get("outboundLineId")));
    }

    private boolean physicalOutbound(JSONObject group, JSONObject source, JSONObject outbound) {
        if (!same(outbound.get("actionType"), 9) || !same(outbound.get("originalOutboundId"), 0)
                || !same(outbound.get("quantity"), source.get("quantity"))
                || !product(group, outbound) || outbound.getLongValue("mapId") <= 0
                || outbound.getLongValue("migrationBatchId") <= 0
                || !Objects.toString(outbound.get("operationId"), "").startsWith("MIG-OUTBOUND-")) {
            return false;
        }
        JSONObject owner = unique(rows(group, "ownerships"), row -> same(row.get("ownershipId"), outbound.get("ownershipId")));
        JSONObject origin = unique(rows(group, "origins"), row ->
                same(row.get("receiptMovementDetailId"), outbound.get("receiptMovementDetailId")));
        if (owner == null || origin == null || !identity(group, origin) || !product(group, owner)
                || !same(owner.get("ownershipType"), 0) || !publicScope(owner)
                || !same(origin.get("originStatus"), 0) || !same(origin.get("costScopeType"), 0) || !publicScope(origin)
                || !same(origin.get("legacyIbdId"), source.get("originalIbdId"))
                || !same(origin.get("migrationBatchId"), outbound.get("migrationBatchId"))
                || !same(owner.get("receiptMovementDetailId"), outbound.get("receiptMovementDetailId"))
                || !same(origin.get("warehouseId"), source.get("outboundWarehouseId"))
                || !same(origin.get("positionId"), source.get("outboundPositionId"))
                || !same(owner.get("originalQuantity"), owner.get("ownershipQty"))
                || owner.getBigDecimal("originalQuantity") == null
                || owner.getBigDecimal("originalQuantity").compareTo(source.getBigDecimal("quantity")) < 0) {
            return false;
        }
        return rows(group, "outbounds").stream().noneMatch(row -> same(row.get("originalOutboundId"), outbound.get("outboundId")))
                && rows(group, "settlements").stream().noneMatch(row ->
                same(row.get("outboundId"), outbound.get("outboundId"))
                        || same(row.get("movementDetailId"), outbound.get("movementDetailId")))
                && rows(group, "costReferences").stream().noneMatch(row -> same(row.get("outboundId"), outbound.get("outboundId")))
                && rows(group, "ownershipChanges").stream().noneMatch(row ->
                same(row.get("sourceOwnershipId"), owner.get("ownershipId"))
                        || same(row.get("targetOwnershipId"), owner.get("ownershipId")))
                && rows(group, "transferPairs").stream().noneMatch(row -> same(row.get("obdId"), source.get("obdId")));
    }

    private boolean unreceivedTransit(JSONObject group, JSONObject source, JSONObject outbound, JSONObject transit) {
        if (!identity(group, transit) || !same(transit.get("transitType"), 3) || !same(transit.get("billType"), 20)
                || !same(transit.get("status"), 0) || transit.get("completedAt") != null || transit.get("closedAt") != null
                || !publicScope(transit)
                || !same(transit.get("formedQuantity"), source.get("quantity"))
                || !same(transit.get("remainingQuantity"), source.get("quantity"))
                || List.of("increasedQuantity", "receivedQuantity", "releasedQuantity").stream()
                .anyMatch(field -> !same(transit.get(field), 0))) {
            return false;
        }
        // 迁移在途仓ID和明细transitId可为0；仅在同代原调出行映射及形成流水双证时兼容。
        return same(transit.get("mapStatus"), 1) && transit.getLongValue("mapId") > 0
                && same(transit.get("migrationBatchId"), outbound.get("migrationBatchId"))
                && "wms_transfer_out_product_detail".equals(transit.getString("sourceTable"))
                && same(transit.get("sourcePrimaryKey"), source.get("outboundLineId"))
                && ("ORDER:" + source.get("outboundBillId")).equals(transit.getString("sourceSubKey"))
                && compatibleId(transit.get("sourceWarehouseId"), source.get("sourceWarehouseId"))
                && compatibleId(transit.get("destinationWarehouseId"), source.get("destinationWarehouseId"))
                && same(transit.get("actionType"), 11)
                && Objects.toString(transit.get("operationId"), "").startsWith("MIG-TRANSIT_FORM-")
                && transit.getLongValue("movementDetailId") > 0
                && compatibleId(transit.get("detailTransitId"), transit.get("transitId"))
                && same(transit.get("movementQuantity"), source.get("quantity"))
                && same(transit.get("movementBillType"), 20)
                && same(transit.get("movementBillId"), source.get("outboundBillId"))
                && same(transit.get("movementLineId"), source.get("outboundLineId"))
                && same(transit.get("movementPdId"), group.get("pdId"))
                && same(transit.get("movementSkuPdId"), group.get("skuPdId"))
                && same(transit.get("movementWarehouseType"), group.get("warehouseType"))
                && transit.getDate("formedAt") != null && transit.getDate("formedAt").equals(transit.getDate("effectiveAt"));
    }

    private boolean identity(JSONObject group, JSONObject row) {
        return product(group, row) && List.of("tenantId", "orgId").stream().allMatch(field -> same(group.get(field), row.get(field)));
    }

    private boolean product(JSONObject group, JSONObject row) {
        return List.of("pdId", "skuPdId", "warehouseType").stream().allMatch(field -> same(group.get(field), row.get(field)));
    }

    private boolean publicScope(JSONObject row) {
        return List.of("orderType", "orderId", "orderLineId").stream().allMatch(field -> same(row.get(field), 0));
    }

    private boolean compatibleId(Object actual, Object expected) {
        return same(actual, 0) || same(actual, expected);
    }

    private JSONObject unique(List<JSONObject> rows, Predicate<JSONObject> predicate) {
        List<JSONObject> matches = rows.stream().filter(predicate).toList();
        return matches.size() == 1 ? matches.get(0) : null;
    }

    private boolean same(Object left, Object right) {
        if (left == null || right == null) {
            return false;
        }
        BigDecimal actual = numeric(left.toString());
        BigDecimal expected = numeric(right.toString());
        if (actual != null && expected != null) {
            return actual.compareTo(expected) == 0;
        }
        return left.toString().equals(right.toString());
    }

    /**
     * 跨库JSON中的tinyint(1)可能呈现为true/false，按1/0归一后参与数值比较，避免解析异常中断整页。
     *
     * @param value 原始字段文本
     * @return 可比较的十进制值；非数值返回null
     */
    private BigDecimal numeric(String value) {
        String normalized = value.trim();
        if ("true".equalsIgnoreCase(normalized)) {
            return BigDecimal.ONE;
        }
        if ("false".equalsIgnoreCase(normalized)) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(normalized);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private List<JSONObject> rows(JSONObject group, String field) {
        return group.getJSONArray(field).toJavaList(JSONObject.class);
    }
}
