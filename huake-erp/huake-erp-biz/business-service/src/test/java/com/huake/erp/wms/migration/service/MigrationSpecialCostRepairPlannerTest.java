package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.wms.migration.model.MigrationCostRepairPlan;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 专项成本整组纯计算回归，不连接数据库、不创建业务记录。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
class MigrationSpecialCostRepairPlannerTest {
    private final MigrationSpecialCostRepairPlanner planner = new MigrationSpecialCostRepairPlanner(
            new MigrationDigestService());

    @Test
    void dualMethodsMoveTheirOwnAmountsAndKeepPublicDemand() {
        JSONObject group = group();
        String original = group.toJSONString();
        MigrationCostRepairPlan plan = planner.plan(group, 30L, List.of());
        assertEquals(6, plan.getResult().getStatus());
        assertEquals(original, group.toJSONString());
        assertEquals(1, plan.getLayerInserts().size());
        assertDecimal("30", plan.getLayerInserts().get(0).get("amount"));
        assertDecimal("7", plan.getLayerUpdates().get(0).get("newQuantity"));
        assertDecimal("70", plan.getPoolUpdates().get(1).get("newAmount"));
        assertDecimal("140", plan.getPoolUpdates().get(0).get("newAmount"));
        assertEquals(2, plan.getPoolInserts().size());
    }

    @Test
    void sourceInsufficiencyLeavesNoPartialWrites() {
        JSONObject group = group();
        group.getJSONArray("ownerships").getJSONObject(0).put("ownershipQty", 8);
        MigrationCostRepairPlan plan = planner.plan(group, 30L, List.of());
        assertEquals(3, plan.getResult().getStatus());
        assertTrue(plan.getLayerUpdates().isEmpty());
        assertTrue(plan.getPoolUpdates().isEmpty());
        assertTrue(plan.getLayerInserts().isEmpty());
    }

    @Test
    void actualUnsettledOutboundIsIncludedEvenWhenPendingIsZero() {
        JSONObject group = group();
        group.getJSONArray("outbounds").add(JSON.parseObject("""
                {"outboundId":99,"ownershipId":2,"actionType":9,"quantity":3,"originalOutboundId":0,
                 "movementId":100,"movementDetailId":101,"pdId":1,"skuPdId":4,"warehouseType":4}
                """));
        MigrationCostRepairPlan plan = planner.plan(group, 30L, List.of());
        assertEquals(6, plan.getResult().getStatus());
        assertDecimal("3", plan.getLayerInserts().get(0).get("quantity"));
    }

    @Test
    void oneCompletedMethodCannotBeTreatedAsCompletelyUnsettled() {
        JSONObject group = group();
        group.getJSONArray("outbounds").add(JSON.parseObject("""
                {"outboundId":99,"ownershipId":2,"actionType":9,"quantity":3,"originalOutboundId":0,
                 "movementId":100,"movementDetailId":101,"pdId":1,"skuPdId":4,"warehouseType":4}
                """));
        group.getJSONArray("settlements").add(JSON.parseObject("""
                {"outboundId":99,"quantity":3,"status":2,"costMethod":1,
                 "costScopeType":1,"orderType":13,"orderId":88,"orderLineId":77}
                """));
        MigrationCostRepairPlan plan = planner.plan(group, 30L, List.of());
        assertEquals("COST_OUTBOUND_SETTLEMENT_PAIR_CONFLICT", plan.getResult().getReasonCode());
        assertTrue(plan.getLayerInserts().isEmpty());
    }

    @Test
    void skuWithDifferentProductIdentityIsBlocked() {
        JSONObject group = group();
        group.getJSONArray("ownerships").getJSONObject(1).put("pdId", 2);
        assertTrue(planner.plan(group, 30L, List.of()).getIssues().stream()
                .anyMatch(row -> "COST_PRODUCT_IDENTITY_CONFLICT".equals(row.getString("code"))));
    }

    @Test
    void missingDirectOwnershipEvidenceBlocksActualOutbound() {
        JSONObject group = group();
        group.getJSONArray("outbounds").add(JSON.parseObject("""
                {"outboundId":99,"ownershipId":0,"actionType":9,"quantity":3}
                """));
        assertEquals(3, planner.plan(group, 30L, List.of()).getResult().getStatus());
    }

    @Test
    void excludedOrderIsReservedAndNotWritten() {
        MigrationCostRepairPlan plan = planner.plan(group(), 30L, List.of(999L));
        assertEquals(2, plan.getResult().getStatus());
        assertTrue(plan.getLayerInserts().isEmpty());
    }

    @Test
    void fifoPoolMismatchBlocksAllMethods() {
        JSONObject group = group();
        group.getJSONArray("pools").getJSONObject(1).put("amount", 99);
        assertEquals("COST_FIFO_LAYER_POOL_MISMATCH", planner.plan(group, 30L, List.of()).getResult().getReasonCode());
    }

    @Test
    void alreadySatisfiedGroupHasNoBusinessWrites() {
        JSONObject group = group();
        group.getJSONArray("ownerships").getJSONObject(0).put("ownershipQty", 10);
        group.getJSONArray("ownerships").getJSONObject(1).put("ownershipQty", 0);
        MigrationCostRepairPlan plan = planner.plan(group, 30L, List.of());
        assertEquals(2, plan.getResult().getStatus());
        assertTrue(plan.getLayerUpdates().isEmpty());
        assertTrue(plan.getPoolUpdates().isEmpty());
        assertTrue(plan.getIssues().isEmpty());
    }

    @Test
    void invalidPublicCostMethodsAreBlockedBeforeSplit() {
        for (List<Integer> methods : List.of(List.of(0, 2), List.of(2, 3))) {
            JSONObject group = group();
            for (int index = 0; index < methods.size(); index++) {
                group.getJSONArray("pools").getJSONObject(index).put("costMethod", methods.get(index));
            }
            var plan = planner.plan(group, 30L, List.of());
            assertEquals(3, plan.getResult().getStatus());
            assertTrue(plan.getIssues().stream().anyMatch(row -> "COST_POOL_DIMENSION_CONFLICT".equals(row.getString("code"))
                    && "costMethod".equals(row.getString("field"))));
            assertNoWrites(plan);
        }
    }

    @Test
    void invalidOrDuplicateSpecialCostMethodsAreBlockedBeforeSplit() {
        for (List<Integer> methods : List.of(List.of(0, 2), List.of(0, 0))) {
            JSONObject group = group();
            for (int index = 0; index < methods.size(); index++) {
                JSONObject special = new JSONObject(group.getJSONArray("pools").getJSONObject(0));
                special.put("id", 30 + index);
                special.put("costScopeType", 1);
                special.put("orderType", 13);
                special.put("orderId", 88);
                special.put("orderLineId", 77);
                special.put("costMethod", methods.get(index));
                special.put("quantity", 0);
                special.put("amount", 0);
                group.getJSONArray("pools").add(special);
            }
            var plan = planner.plan(group, 30L, List.of());
            assertEquals(3, plan.getResult().getStatus());
            assertTrue(plan.getIssues().stream().anyMatch(row -> "COST_POOL_DIMENSION_CONFLICT".equals(row.getString("code"))
                    && row.getLongValue("sourceId") >= 30));
            assertNoWrites(plan);
        }
    }

    @Test
    void independentOwnershipOutboundAndSettlementIssuesAreAllPreserved() {
        JSONObject group = group();
        group.getJSONArray("ownerships").getJSONObject(0).put("ownershipQty", -1);
        group.getJSONArray("ownerships").getJSONObject(1).put("pdId", 2);
        group.getJSONArray("outbounds").add(JSON.parseObject("""
                {"outboundId":90,"ownershipId":2,"actionType":9,"quantity":3}
                """));
        group.getJSONArray("outbounds").add(JSON.parseObject("""
                {"outboundId":91,"ownershipId":99,"actionType":8,"quantity":-1}
                """));
        group.getJSONArray("settlements").add(JSON.parseObject("""
                {"id":900,"outboundId":90,"costMethod":1,"status":1,"quantity":2,
                 "costScopeType":0,"orderType":0,"orderId":0,"orderLineId":0}
                """));
        var plan = planner.plan(group, 30L, List.of());
        assertEquals(3, plan.getResult().getStatus());
        for (String field : List.of("ownershipQty", "pdId", "ownershipId", "actionType", "quantity",
                "costMethods", "status", "costScopeType", "orderType", "orderId", "orderLineId", "netDemand")) {
            assertTrue(plan.getIssues().stream().anyMatch(row -> field.equals(row.getString("field"))), field);
        }
        assertTrue(plan.getIssues().stream().anyMatch(row -> row.getLongValue("sourceId") == 900
                && "status".equals(row.getString("field")) && row.getIntValue("sourceValue") == 1));
        assertNoWrites(plan);
    }

    @Test
    void reverseMissingOriginalAndAnotherBadSourceBothBlockWithoutNetGuess() {
        JSONObject group = group();
        group.getJSONArray("outbounds").add(JSON.parseObject("""
                {"outboundId":90,"ownershipId":2,"actionType":10,"quantity":1,"originalOutboundId":999}
                """));
        group.getJSONArray("outbounds").add(JSON.parseObject("""
                {"outboundId":91,"ownershipId":99,"actionType":9,"quantity":1}
                """));
        var plan = planner.plan(group, 30L, List.of());
        for (String field : List.of("originalOutboundId", "ownershipId", "netDemand")) {
            assertTrue(plan.getIssues().stream().anyMatch(row -> field.equals(row.getString("field"))), field);
        }
        assertNoWrites(plan);
    }

    @Test
    void successCarriesActualSpecialGapIssue() {
        var plan = planner.plan(group(), 30L, List.of());
        assertEquals(6, plan.getResult().getStatus());
        JSONObject issue = plan.getIssues().get(0);
        assertEquals("SPECIAL_COST_GAP", issue.getString("code"));
        assertEquals(88L, issue.getLong("sourceId"));
        assertDecimal("0", issue.get("targetValue"));
        assertDecimal("3", issue.get("sourceValue"));
        assertTrue(JSON.parseObject(plan.getResult().getAfterPayload()).getJSONArray("issues").size() > 0);
    }

    @Test
    void malformedPoolNumberEscapesInsteadOfBecomingCertainBusinessBlock() {
        JSONObject group = group();
        group.getJSONArray("pools").getJSONObject(0).put("quantity", "not-a-number");
        RuntimeException error = assertThrows(RuntimeException.class, () -> planner.plan(group, 30L, List.of()));
        assertFalse(String.valueOf(error.getMessage()).matches("COST_[A-Z0-9_]+"));
    }

    @Test
    void publicOriginStaysPublicDespiteOtherOrderOwnershipFields() {
        JSONObject group = group();
        JSONObject origin = group.getJSONArray("origins").getJSONObject(1);
        origin.put("costScopeType", 0);
        origin.put("saleOrderCode", "—");
        var plan = planner.plan(group, 30L, List.of());
        assertEquals(2, plan.getResult().getStatus());
        assertNoWrites(plan);
    }

    @Test
    void anotherPublicInboundCannotSupplyOriginalSpecialGap() {
        JSONObject group = group();
        group.getJSONArray("layers").getJSONObject(0).put("movementDetailId", 999);
        var plan = planner.plan(group, 30L, List.of());
        assertEquals(3, plan.getResult().getStatus());
        assertTrue(plan.getIssues().stream().anyMatch(row ->
                "COST_ORIGINAL_INBOUND_LAYER_INSUFFICIENT".equals(row.getString("code"))));
        assertNoWrites(plan);
    }

    @Test
    void missingOrAmbiguousOriginNeverFallsBackToCurrentOwnership() {
        for (boolean ambiguous : List.of(false, true)) {
            JSONObject group = group();
            if (ambiguous) {
                group.getJSONArray("origins").add(new JSONObject(group.getJSONArray("origins").getJSONObject(1)));
            } else {
                group.put("origins", List.of());
            }
            var plan = planner.plan(group, 30L, List.of());
            assertEquals(3, plan.getResult().getStatus());
            assertTrue(plan.getIssues().stream().anyMatch(row ->
                    "COST_ORIGINAL_INBOUND_IDENTITY_UNPROVEN".equals(row.getString("code"))));
            assertNoWrites(plan);
        }
    }

    @Test
    void publicOriginWithSpecialSettlementsBlocksWithoutChangingEffectiveAmounts() {
        JSONObject group = group();
        group.getJSONArray("origins").getJSONObject(1).put("costScopeType", 0);
        group.getJSONArray("outbounds").add(JSON.parseObject("""
                {"outboundId":99,"ownershipId":2,"actionType":9,"quantity":3}
                """));
        for (int method = 0; method <= 1; method++) {
            group.getJSONArray("settlements").add(JSON.parseObject("""
                    {"id":900,"outboundId":99,"quantity":3,"status":2,"costMethod":0,
                     "costScopeType":1,"orderType":13,"orderId":88,"orderLineId":77}
                    """));
            group.getJSONArray("settlements").getJSONObject(method).put("costMethod", method);
        }
        var plan = planner.plan(group, 30L, List.of());
        assertEquals(3, plan.getResult().getStatus());
        assertTrue(plan.getIssues().stream().anyMatch(row -> "costScopeType".equals(row.getString("field"))
                && row.getIntValue("targetValue") == 0 && row.getIntValue("sourceValue") == 1));
        assertNoWrites(plan);
    }

    @Test
    void sufficientOrderTotalFromAnotherInboundDoesNotHideSourceGap() {
        JSONObject group = group();
        JSONObject origin = new JSONObject(group.getJSONArray("origins").getJSONObject(1));
        origin.put("receiptMovementDetailId", 13);
        origin.put("legacyIbdId", 113);
        group.getJSONArray("origins").add(origin);
        JSONObject ownership = new JSONObject(group.getJSONArray("ownerships").getJSONObject(1));
        ownership.put("ownershipId", 3);
        ownership.put("receiptMovementDetailId", 13);
        ownership.put("ownershipQty", 0);
        group.getJSONArray("ownerships").add(ownership);
        JSONObject layer = new JSONObject(group.getJSONArray("layers").getJSONObject(0));
        layer.put("id", 30);
        layer.put("movementDetailId", 13);
        layer.put("quantity", 3);
        layer.put("amount", 30);
        layer.putAll(origin);
        group.getJSONArray("layers").add(layer);
        for (int method = 0; method <= 1; method++) {
            JSONObject pool = new JSONObject(layer);
            pool.put("id", 40 + method);
            pool.put("costMethod", method);
            group.getJSONArray("pools").add(pool);
        }
        var plan = planner.plan(group, 30L, List.of());
        assertEquals(3, plan.getResult().getStatus());
        assertTrue(plan.getIssues().stream().anyMatch(row ->
                "COST_SPECIAL_EXCESS_REQUIRES_SOURCE_PROOF".equals(row.getString("code"))));
        assertNoWrites(plan);
    }

    @Test
    void orphanSpecialLayerWithoutVerifiedOriginCannotBeSkipped() {
        JSONObject group = group();
        JSONObject layer = new JSONObject(group.getJSONArray("layers").getJSONObject(0));
        layer.put("id", 30);
        layer.put("movementDetailId", 999);
        layer.put("costScopeType", 1);
        layer.put("orderType", 13);
        layer.put("orderId", 888);
        layer.put("orderLineId", 777);
        layer.put("quantity", 0);
        layer.put("amount", 0);
        group.getJSONArray("layers").add(layer);
        var plan = planner.plan(group, 30L, List.of());
        assertEquals(3, plan.getResult().getStatus());
        assertTrue(plan.getIssues().stream().anyMatch(row -> row.getLongValue("sourceId") == 30
                && "COST_ORIGINAL_INBOUND_IDENTITY_UNPROVEN".equals(row.getString("code"))));
        assertNoWrites(plan);
    }

    private void assertNoWrites(MigrationCostRepairPlan plan) {
        assertTrue(plan.getLayerUpdates().isEmpty());
        assertTrue(plan.getLayerInserts().isEmpty());
        assertTrue(plan.getPoolUpdates().isEmpty());
        assertTrue(plan.getPoolInserts().isEmpty());
    }

    private void assertDecimal(String expected, Object actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(new BigDecimal(actual.toString())));
    }

    private JSONObject group() {
        return JSON.parseObject("""
                {"targetId":1,"pdId":1,"skuPdId":4,"warehouseType":4,
                 "ownerships":[
                  {"ownershipId":1,"pdId":1,"skuPdId":4,"warehouseType":4,"receiptMovementDetailId":11,"ownershipType":0,
                   "orderType":0,"orderId":0,"orderLineId":0,"ownershipQty":7},
                  {"ownershipId":2,"pdId":1,"skuPdId":4,"warehouseType":4,"receiptMovementDetailId":12,"ownershipType":1,
                   "orderType":13,"orderId":88,"orderLineId":77,"ownershipQty":3}],
                 "outbounds":[],"settlements":[],
                 "origins":[
                  {"receiptMovementDetailId":11,"legacyIbdId":111,"originStatus":0,"saleOrderCode":"—",
                   "pdId":1,"skuPdId":4,"warehouseType":4,"costScopeType":0,"orderType":0,"orderId":0,"orderLineId":0},
                  {"receiptMovementDetailId":12,"legacyIbdId":112,"originStatus":0,"saleOrderCode":"EO-1",
                   "pdId":1,"skuPdId":4,"warehouseType":4,"costScopeType":1,"orderType":13,"orderId":88,"orderLineId":77}],
                 "layers":[{"id":10,"pdId":1,"costScopeType":0,"orderType":0,"orderId":0,"orderLineId":0,
                   "quantity":10,"amount":100,"version":0,"costMethod":1,"status":0,"layerNo":"MIG-LAYER-in",
                   "movementDetailId":12}],
                 "pools":[
                  {"id":20,"pdId":1,"costScopeType":0,"orderType":0,"orderId":0,"orderLineId":0,
                   "costMethod":0,"quantity":10,"amount":200,"version":0},
                  {"id":21,"pdId":1,"costScopeType":0,"orderType":0,"orderId":0,"orderLineId":0,
                   "costMethod":1,"quantity":10,"amount":100,"version":0}]}
                """);
    }
}
