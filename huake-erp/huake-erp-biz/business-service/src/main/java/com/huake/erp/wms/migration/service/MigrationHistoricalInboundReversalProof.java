package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSONObject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * 以原IBD、真实冲销流水和双账封存证明归属全量冲销，不把冲销误作专项转移。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MigrationHistoricalInboundReversalProof {
    private final MigrationHistoricalConsumptionProofPlanner proofPlanner;

    /**
     * 逐条覆盖归属冲销与type4双账，返回保留原金额的历史冲销事实供完整时序重建。
     *
     * @param group 当前完整组、原IBD及冲销流水和不可变封存
     * @return 每次冲销唯一FIFO事实，附原层、源归属及正确历史范围
     */
    public List<JSONObject> reversalFacts(JSONObject group) {
        log.debug("开始核实历史入库冲销成本事实 target={}", group.get("targetId"));
        // 1. 完整覆盖归属冲销与双账事件，不将未知变化留在计划之外。
        List<JSONObject> changes = rows(group, "ownershipChanges");
        List<JSONObject> settlements = rows(group, "settlements");
        require(changes.stream().map(row -> row.getLong("sourceOwnershipId")).distinct().count() == changes.size());
        require(settlements.stream().filter(row -> same(row.get("settlementType"), 4)).count() == changes.size() * 2L);
        List<JSONObject> facts = new ArrayList<>();
        // 所有变化都必须有完整证明，不能只返回可识别子集而遗漏真实转移或部分冲销。
        for (JSONObject change : changes) {
            JSONObject owner = unique(rows(group, "ownerships"), row -> same(row.get("ownershipId"), change.get("sourceOwnershipId")));
            JSONObject origin = unique(rows(group, "origins"), row ->
                    same(row.get("receiptMovementDetailId"), owner.get("receiptMovementDetailId")));
            require(physicalReversal(group, change, owner, origin));
            JSONObject fifo = null;
            JSONObject initialFifo = null;
            for (int method : List.of(0, 1)) {
                JSONObject initial = unique(settlements, row -> same(row.get("costMethod"), method)
                        && same(row.get("settlementType"), 0)
                        && same(row.get("movementDetailId"), owner.get("receiptMovementDetailId")));
                JSONObject reverse = unique(settlements, row -> same(row.get("costMethod"), method)
                        && same(row.get("settlementType"), 4) && same(row.get("movementDetailId"), change.get("movementDetailId")));
                require(settlementPair(group, change, origin, initial, reverse));
                if (method == 1) {
                    fifo = reverse;
                    initialFifo = initial;
                }
            }
            require(fifo != null && initialFifo != null);
            String sourceKey = initialFifo.getString("factKey");
            JSONObject layer = unique(rows(group, "layers"), row -> sourceKey.equals(row.getString("sourceKey")));
            require(product(group, layer) && same(layer.get("originalQuantity"), initialFifo.get("quantity"))
                    && same(layer.get("originalAmount"), initialFifo.get("amount")));
            // 2. 保留原结转量额，另附已证明来源层和历史范围供整组重放。
            JSONObject fact = new JSONObject(fifo);
            fact.put("originalLayerId", layer.get("id"));
            fact.put("sourceOwnershipId", owner.get("ownershipId"));
            fact.put("originalReceiptMovementDetailId", owner.get("receiptMovementDetailId"));
            for (String field : List.of("costScopeType", "orderType", "orderId", "orderLineId")) {
                fact.put(field, origin.get(field));
            }
            facts.add(fact);
        }
        log.debug("历史入库冲销成本核实 target={} reversals={}", group.get("targetId"), facts.size());
        return facts;
    }

    private boolean physicalReversal(JSONObject group, JSONObject change, JSONObject owner, JSONObject origin) {
        if (!same(change.get("changeType"), 2) || !same(change.get("targetOwnershipId"), 0)
                || !same(change.get("reverseActionType"), 4) || !same(owner.get("ownershipQty"), 0)
                || !same(owner.get("originalQuantity"), change.get("quantity"))
                || !same(origin.get("quantity"), change.get("quantity"))
                || !same(change.get("reverseQuantity"), change.get("quantity"))
                || change.getBigDecimal("quantity") == null || change.getBigDecimal("quantity").signum() <= 0
                || !product(group, owner) || !product(group, origin)
                || !same(origin.get("tenantId"), group.get("tenantId")) || !same(origin.get("orgId"), group.get("orgId"))
                || !same(origin.get("originStatus"), 0) || !same(origin.get("receiptActionType"), 3)
                || !same(change.get("reversePdId"), group.get("pdId"))
                || !same(change.get("reverseSkuPdId"), group.get("skuPdId"))
                || !same(change.get("reverseWarehouseType"), group.get("warehouseType"))
                || !same(change.get("reverseOriginalMovementDetailId"), owner.get("receiptMovementDetailId"))
                || !Objects.equals(change.getString("operationId"), change.getString("reverseOperationId"))
                || !Objects.toString(change.get("operationId"), "").startsWith("MIG-INBOUND-")
                || !(change.get("operationId") + ":REVERSE:" + owner.get("ownershipId") + ":0").equals(change.getString("changeKey"))
                || !sameTime(change, "effectiveAt", change, "reverseEffectiveAt")) {
            return false;
        }
        // 已全量冲销的历史公共占位归属不再承载存量；历史专项由原IBD证明，不覆写该零量归属。
        boolean closedPublicPlaceholder = same(origin.get("costScopeType"), 1)
                && List.of("ownershipType", "orderType", "orderId", "orderLineId").stream().allMatch(field -> same(owner.get(field), 0));
        for (String field : List.of("costScopeType", "orderType", "orderId", "orderLineId")) {
            if (!same(origin.get(field), owner.get(field.equals("costScopeType") ? "ownershipType" : field)) && !closedPublicPlaceholder) {
                return false;
            }
        }
        List<JSONObject> candidates = rows(origin, "originCandidates");
        return !candidates.isEmpty() && candidates.stream().allMatch(row -> same(row.get("recordStatus"), 2)
                && same(row.get("ibdId"), origin.get("legacyIbdId")) && same(row.get("sourceQuantity"), change.get("quantity"))
                && same(row.get("tenantId"), group.get("tenantId")) && same(row.get("orgId"), group.get("orgId"))
                && same(row.get("pdId"), group.get("pdId")) && same(row.get("skuPdId"), group.get("skuPdId"))
                && sameTime(row, "rushBackTime", change, "effectiveAt"))
                && rows(group, "outbounds").stream().noneMatch(row -> same(row.get("ownershipId"), owner.get("ownershipId")));
    }

    private boolean settlementPair(JSONObject group, JSONObject change, JSONObject origin, JSONObject initial, JSONObject reverse) {
        if (!product(group, initial) || !product(group, reverse) || !same(initial.get("status"), 2) || !same(reverse.get("status"), 2)
                || !same(reverse.get("originalSettlementId"), initial.get("id"))
                || !same(initial.get("quantity"), change.get("quantity")) || !same(reverse.get("quantity"), change.get("quantity"))
                || !same(initial.get("replayBatchId"), reverse.get("replayBatchId"))
                || !same(initial.get("sourceMigrationBatchId"), origin.get("migrationBatchId"))
                || !same(reverse.get("sourceMigrationBatchId"), origin.get("migrationBatchId"))
                || !same(initial.get("movementId"), origin.get("receiptMovementId"))
                || !same(reverse.get("movementId"), change.get("movementId"))
                || !sameTime(reverse, "effectiveAt", change, "effectiveAt")
                || initial.getDate("effectiveAt") == null || initial.getDate("effectiveAt").after(reverse.getDate("effectiveAt"))
                || !same(reverse.get("outboundId"), 0)) {
            return false;
        }
        String prefix = "wms_inv_ibd_record:" + origin.get("legacyIbdId");
        return ("MIG-COST-" + initial.get("movementDetailId")).equals(initial.getString("factKey"))
                && ("MIG-COST-" + reverse.get("movementDetailId")).equals(reverse.getString("factKey"))
                && (prefix + ":" + initial.get("factKey")).equals(initial.getString("settlementOrderKey"))
                && (prefix + ":REVERSE_INBOUND:ROOT:" + reverse.get("factKey")).equals(reverse.getString("settlementOrderKey"))
                && frozen(group, initial) && frozen(group, reverse);
    }

    private boolean frozen(JSONObject group, JSONObject row) {
        JSONObject target = new JSONObject(row);
        target.put("tenantId", group.get("tenantId"));
        target.put("orgId", group.get("orgId"));
        return proofPlanner.frozenResult(JSONObject.of("target", target, "frozenResults", group.get("frozenResults"))) != null;
    }

    private boolean product(JSONObject group, JSONObject row) {
        return List.of("pdId", "skuPdId", "warehouseType").stream().allMatch(field -> same(group.get(field), row.get(field)));
    }

    private boolean sameTime(JSONObject left, String leftField, JSONObject right, String rightField) {
        return left.getDate(leftField) != null && left.getDate(leftField).equals(right.getDate(rightField));
    }

    private JSONObject unique(List<JSONObject> rows, Predicate<JSONObject> predicate) {
        List<JSONObject> matches = rows.stream().filter(predicate).toList();
        require(matches.size() == 1);
        return matches.get(0);
    }

    private boolean same(Object left, Object right) {
        return left != null && right != null && new BigDecimal(left.toString()).compareTo(new BigDecimal(right.toString())) == 0;
    }

    private List<JSONObject> rows(JSONObject group, String field) {
        require(group.getJSONArray(field) != null);
        return group.getJSONArray(field).toJavaList(JSONObject.class);
    }

    private void require(boolean value) {
        if (!value) {
            throw new IllegalArgumentException("COST_SCOPE_HISTORY_TRANSFER_UNPROVEN");
        }
    }
}
