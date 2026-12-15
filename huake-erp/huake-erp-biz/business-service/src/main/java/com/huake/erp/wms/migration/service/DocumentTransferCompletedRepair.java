package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.migration.model.DocumentRepairChange;
import com.huake.erp.wms.migration.model.DocumentRepairPlan;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.huake.erp.wms.migration.model.DocumentRepairData.id;
import static com.huake.erp.wms.migration.model.DocumentRepairData.quantity;
import static com.huake.erp.wms.migration.model.DocumentRepairData.same;

/**
 * 已完成历史调拨只补缺失来源身份，原分配、实际出库与入库实收必须逐行守恒。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
public final class DocumentTransferCompletedRepair {
    private static final List<String> FIXED = List.of("id", "orderId", "lineKey", "pdId", "skuPdId",
            "warehouseId", "positionId", "quantity", "externalBatchNo");
    private static final List<String> IDENTITY = List.of("pdId", "skuPdId", "systemBatchNo", "externalBatchNo");

    private DocumentTransferCompletedRepair() {
    }

    /**
     * 仅适用于完成单的原行补空，不允许拆行、换批、改数量或把执行中单视为历史完成。
     *
     * @param target   调拨出库单
     * @param data     完整本地来源及下游明细
     * @param evidence 原分配和两侧完整库存事实
     * @param plan     待加入入库来源补全的计划
     */
    public static void plan(Map<String, Object> target, Map<String, List<Map<String, Object>>> data,
                            List<Map<String, Object>> evidence, DocumentRepairPlan plan) {
        require(Objects.equals(id(target, "billStatus"), 3L) && !data.get("downstream").isEmpty()
                && data.get("downstream").stream().allMatch(row -> Objects.equals(id(row, "billStatus"), 3L))
                && plan.getTransferInserts().isEmpty() && data.get("drafts").isEmpty());
        // 空外部批次号不因NULL与空串差异重写历史原值，专项只补系统批次字段。
        for (DocumentRepairChange change : plan.getTransferUpdates()) {
            if (blank(change.before().get("externalBatchNo")) && blank(change.after().get("externalBatchNo"))) {
                change.after().put("externalBatchNo", change.before().get("externalBatchNo"));
            }
        }
        plan.getTransferUpdates().removeIf(change -> same(change.before(), change.after(),
                List.of("systemBatchNo", "systemBatchType")) && same(change.before(), change.after(), FIXED));
        for (DocumentRepairChange change : plan.getTransferUpdates()) {
            require(same(change.before(), change.after(), FIXED));
            for (String field : List.of("systemBatchNo", "systemBatchType")) {
                require(same(change.before(), change.after(), List.of(field)) || blank(change.before().get(field)));
            }
        }
        List<Map<String, Object>> inbound = data.getOrDefault("inboundDetails", List.of());
        require(!inbound.isEmpty());
        require(data.get("downstream").stream().allMatch(parent -> inbound.stream()
                .anyMatch(row -> Objects.equals(id(row, "orderId"), id(parent, "id")))));
        for (Map<String, Object> original : data.get("details")) {
            Map<String, Object> wanted = plan.getTransferUpdates().stream()
                    .filter(change -> Objects.equals(id(change.before(), "id"), id(original, "id")))
                    .map(DocumentRepairChange::after).findFirst().orElse(original);
            proveLine(wanted, inbound, evidence, plan);
        }
        // 所有下游行必须被本次完整货源覆盖，局部SKU范围不能放过未检查的已消费引用。
        require(inbound.stream().allMatch(row -> data.get("details").stream()
                .anyMatch(detail -> Objects.equals(id(detail, "id"), id(row, "sourceDetailId")))));
        require(evidence.stream().filter(row -> Objects.equals(row.get("evidenceKind"), "transferShipment"))
                .allMatch(row -> data.get("details").stream()
                        .anyMatch(detail -> Objects.equals(id(detail, "id"), id(row, "executionLineId")))));
    }

    private static void proveLine(Map<String, Object> wanted, List<Map<String, Object>> inbound,
                                  List<Map<String, Object>> evidence, DocumentRepairPlan plan) {
        require(!blank(wanted.get("systemBatchNo")) && id(wanted, "systemBatchType") != null);
        List<Map<String, Object>> sources = evidence.stream().filter(row -> row.get("evidenceKind") == null
                && Objects.equals(id(row, "anchorId"), id(wanted, "id"))).toList();
        require(sources.size() == 1 && "HISTORICAL_MIGRATION".equals(sources.get(0).get("remark"))
                && same(sources.get(0), wanted, List.of("pdId", "skuPdId", "warehouseId", "positionId",
                "systemBatchNo", "systemBatchType", "quantity")) && sameExternal(sources.get(0), wanted));
        List<Map<String, Object>> shipments = facts(evidence, "transferShipment", id(wanted, "id"));
        proveFacts(shipments, wanted, 9L, 2L, List.of("warehouseId", "positionId"));
        List<Map<String, Object>> children = inbound.stream()
                .filter(row -> Objects.equals(id(row, "sourceDetailId"), id(wanted, "id"))).toList();
        // 历史专项仅接受唯一原行对应唯一完成入库行，多目标拆分仍交给原保护拒绝。
        require(children.size() == 1);
        Map<String, Object> child = children.get(0);
        require(Objects.equals(child.get("sourceLineKey"), wanted.get("lineKey"))
                && same(child, wanted, List.of("pdId", "skuPdId", "quantity")));
        Map<String, Object> expected = new LinkedHashMap<>(child);
        expected.put("systemBatchNo", wanted.get("systemBatchNo"));
        require(sameExternal(child, wanted));
        List<Map<String, Object>> receipts = facts(evidence, "transferReceipt", id(child, "id"));
        proveFacts(receipts, expected, 3L, 1L, List.of("warehouseId", "positionId"));
        require(receipts.stream().allMatch(row -> same(row, wanted, List.of("systemBatchType"))));
        if (!same(child, expected, List.of("systemBatchNo"))) {
            require(blank(child.get("systemBatchNo")));
            plan.getTransferInboundUpdates().add(new DocumentRepairChange(child, expected));
        }
    }

    private static List<Map<String, Object>> facts(List<Map<String, Object>> evidence, String kind, Long lineId) {
        return evidence.stream().filter(row -> Objects.equals(row.get("evidenceKind"), kind)
                && Objects.equals(id(row, "executionLineId"), lineId)).toList();
    }

    /**
     * 仅完整正向事实可用于历史补空，出现冲销或批次分歧继续阻塞，不尝试推测净量。
     */
    private static void proveFacts(List<Map<String, Object>> facts, Map<String, Object> expected,
                                   Long action, Long direction, List<String> positions) {
        require(!facts.isEmpty());
        require(facts.stream().allMatch(row -> Boolean.TRUE.equals(row.get("found"))
                && Objects.equals(id(row, "actionType"), action) && Objects.equals(id(row, "changeDirection"), direction)
                && quantity(row).signum() > 0 && same(row, expected, IDENTITY.stream()
                .filter(field -> !field.equals("externalBatchNo")).toList()) && sameExternal(row, expected)
                && same(row, expected, positions)
                && id(row, "wmsInventoryMovementDetailId") != null && id(row, "wmsInventoryMovementDetailId") > 0));
        require(facts.stream().map(row -> id(row, "wmsInventoryMovementDetailId")).distinct().count() == facts.size());
        require(facts.stream().map(row -> Objects.toString(row.get("costFactKey"), ""))
                .allMatch(key -> !key.isBlank()));
        require(facts.stream().map(row -> row.get("costFactKey")).distinct().count() == facts.size());
        BigDecimal actual = facts.stream().map(row -> quantity(row)).reduce(BigDecimal.ZERO, BigDecimal::add);
        require(actual.compareTo(quantity(expected)) == 0);
    }

    private static boolean blank(Object value) {
        return value == null || value instanceof String text && text.isBlank();
    }

    private static boolean sameExternal(Map<String, Object> first, Map<String, Object> second) {
        return same(first, second, List.of("externalBatchNo"))
                || blank(first.get("externalBatchNo")) && blank(second.get("externalBatchNo"));
    }

    private static void require(boolean condition) {
        if (!condition) {
            throw new IllegalStateException("TRANSFER_DOWNSTREAM_EXECUTING_OR_CONSUMED");
        }
    }
}
