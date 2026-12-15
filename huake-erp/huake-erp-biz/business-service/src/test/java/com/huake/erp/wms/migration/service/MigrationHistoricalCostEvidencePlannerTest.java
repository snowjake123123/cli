package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 历史层来源、量额与程序约束纯计算测试，不访问业务库。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
class MigrationHistoricalCostEvidencePlannerTest {
    private final MigrationHistoricalCostEvidencePlanner planner =
            new MigrationHistoricalCostEvidencePlanner(new MigrationDigestService(),
                    new MigrationHistoricalConsumptionProofPlanner(new MigrationDigestService()));

    @Test
    void tracesInboundSettlementToRealLayerInsteadOfUsingSettlementId() {
        var plan = planner.plan(snapshot(), 30L);
        assertEquals(6, plan.getResult().getStatus());
        JSONObject payload = JSON.parseObject(plan.getEvidenceUpdates().get(0).get("newPayload").toString());
        assertEquals(600L, payload.getJSONArray("layerChanges").getJSONObject(0).getLong("layerId"));
        assertFalse(plan.getEvidenceUpdates().get(0).containsKey("newVersion"));
        assertFalse(plan.getEvidenceUpdates().get(0).containsKey("newAmount"));
    }

    @Test
    void existingCorrectDeltaEvidenceIsSkipped() {
        JSONObject snapshot = snapshot();
        var first = planner.plan(snapshot, 30L);
        snapshot.getJSONObject("target").put("payload", first.getEvidenceUpdates().get(0).get("newPayload"));
        var repeat = planner.plan(snapshot, 30L);
        assertEquals(2, repeat.getResult().getStatus());
        assertTrue(repeat.getEvidenceUpdates().isEmpty());
    }

    @Test
    void incorrectNonemptyLayerIdCanBeCorrectedFromUniqueSource() {
        JSONObject snapshot = snapshot();
        JSONObject payload = JSON.parseObject(snapshot.getJSONObject("target").getString("payload"));
        payload.put("layerChanges", List.of(JSON.parseObject("""
                {"layerId":500,"oldQuantity":3,"newQuantity":0,"oldAmount":30,"newAmount":0}
                """)));
        snapshot.getJSONObject("target").put("payload", payload.toJSONString());
        assertEquals(6, planner.plan(snapshot, 30L).getResult().getStatus());
    }

    @Test
    void noSourceNeverGuessesFromCurrentBalance() {
        JSONObject snapshot = snapshot();
        snapshot.put("settlements", List.of());
        assertEquals(3, planner.plan(snapshot, 30L).getResult().getStatus());
    }

    @Test
    void authoritativeAmountMismatchIsBlockedWithoutRepricing() {
        JSONObject snapshot = snapshot();
        snapshot.getJSONObject("target").put("amount", 31);
        var plan = planner.plan(snapshot, 30L);
        assertEquals("HISTORICAL_FIFO_QUANTITY_AMOUNT_MISMATCH", plan.getResult().getReasonCode());
        assertTrue(plan.getEvidenceUpdates().isEmpty());
    }

    @Test
    void transferredScopeCannotBeRecoveredByEvidenceBackfill() {
        JSONObject snapshot = snapshot();
        JSONObject payload = JSON.parseObject(snapshot.getJSONObject("target").getString("payload"));
        payload.put("scopeTransferred", true);
        snapshot.getJSONObject("target").put("payload", payload.toJSONString());
        assertEquals("HISTORICAL_COST_PROGRAM_CONSTRAINT", planner.plan(snapshot, 30L).getResult().getReasonCode());
    }

    @Test
    void wrongSourceMovementOrDimensionIsBlocked() {
        JSONObject snapshot = snapshot();
        snapshot.getJSONArray("layers").getJSONObject(0).put("movementDetailId", 999);
        assertEquals(3, planner.plan(snapshot, 30L).getResult().getStatus());
        snapshot = snapshot();
        snapshot.getJSONArray("settlements").getJSONObject(0).put("orderId", 999);
        assertEquals(3, planner.plan(snapshot, 30L).getResult().getStatus());
    }

    @Test
    void deltaOnlySliceCannotFabricateHistoricalBeforeAfterOrVersion() {
        JSONObject snapshot = snapshot();
        JSONObject payload = JSON.parseObject(snapshot.getJSONObject("target").getString("payload"));
        JSONObject slice = payload.getJSONArray("fifoLayers").getJSONObject(0);
        slice.remove("oldVersion");
        snapshot.getJSONObject("target").put("payload", payload.toJSONString());
        var result = planner.plan(snapshot, 30L);
        assertEquals("HISTORICAL_LAYER_BEFORE_AFTER_EVIDENCE_MISSING", result.getResult().getReasonCode());
        assertTrue(result.getEvidenceUpdates().isEmpty());
    }

    static JSONObject snapshot() {
        JSONObject dimension = JSON.parseObject("""
                {"tenantId":10,"orgId":20,"pdId":1,"skuPdId":4,"warehouseType":4,
                 "costScopeType":0,"orderType":0,"orderId":0,"orderLineId":0}
                """);
        JSONObject target = new JSONObject(dimension);
        target.put("id", 100);
        target.put("status", 2);
        // 当前代入出库必须同时绑定冻结事实、原业务映射和真实流水，不能只靠相同SKU。
        target.put("replayBatchId", 800);
        target.put("sourceMigrationBatchId", 900);
        target.put("costMethod", 1);
        target.put("settlementType", 1);
        target.put("movementId", 21);
        target.put("movementDetailId", 22);
        target.put("factKey", "MIG-COST-22");
        target.put("settlementOrderKey", "wms_inv_obd_record:122:MIG-COST-22");
        target.put("quantity", 3);
        target.put("amount", 30);
        target.put("version", 7);
        target.put("costResultVersion", 1);
        target.put("payload", """
                {"migration":true,"fifoLayers":[{"layerSettlementId":500,"quantity":3,"amount":30,
                 "oldQuantity":10,"newQuantity":7,"oldAmount":100,"newAmount":70,
                 "oldStatus":0,"newStatus":0,"oldVersion":7}]}
                """);
        JSONObject inbound = new JSONObject(dimension);
        inbound.put("id", 500);
        inbound.put("status", 2);
        inbound.put("settlementType", 0);
        inbound.put("costMethod", 1);
        inbound.put("factKey", "MIG-COST-12");
        inbound.put("settlementOrderKey", "wms_inv_ibd_record:112:MIG-COST-12");
        inbound.put("replayBatchId", 800);
        inbound.put("sourceMigrationBatchId", 900);
        inbound.put("costResultVersion", 1);
        inbound.put("payload", "{\"migration\":true}");
        inbound.put("quantity", 10);
        inbound.put("amount", 100);
        inbound.put("movementId", 11);
        inbound.put("movementDetailId", 12);
        JSONObject layer = new JSONObject(dimension);
        layer.put("id", 600);
        layer.put("sourceKey", "MIG-COST-12");
        layer.put("layerNo", "MIG-LAYER-MIG-COST-12");
        layer.put("originalQuantity", 10);
        layer.put("originalAmount", 100);
        layer.put("status", 0);
        layer.put("version", 7);
        layer.put("movementId", 11);
        layer.put("movementDetailId", 12);
        JSONObject snapshot = new JSONObject();
        snapshot.put("target", target);
        JSONObject origin = new JSONObject(dimension);
        origin.put("receiptMovementDetailId", 12);
        origin.put("legacyIbdId", 112);
        origin.put("originStatus", 0);
        origin.put("saleOrderCode", "—");
        snapshot.put("origins", List.of(origin));
        snapshot.put("facts", List.of(JSON.parseObject("""
                {"replayBatchId":800,"costFactKey":"MIG-COST-12","inventoryMovementId":11,"inventoryMovementDetailId":12,
                 "pdId":1,"skuPdId":4,"warehouseType":4,"quantity":10,"changeDirection":"INCREASE",
                 "actionType":3,"migrationSourceTable":"wms_inv_ibd_record","migrationSourcePrimaryKey":"112"}
                """), JSON.parseObject("""
                {"replayBatchId":800,"costFactKey":"MIG-COST-22","inventoryMovementId":21,"inventoryMovementDetailId":22,
                 "pdId":1,"skuPdId":4,"warehouseType":4,"quantity":3,"changeDirection":"DECREASE",
                 "actionType":9,"migrationSourceTable":"wms_inv_obd_record","migrationSourcePrimaryKey":"122"}
                """)));
        snapshot.put("liveMovements", List.of(JSON.parseObject("""
                {"requestedMovementDetailId":12,"mapId":700,"migrationBatchId":900,
                 "migrationSourceTable":"wms_inv_ibd_record","migrationSourcePrimaryKey":"112",
                 "movementId":11,"movementDetailId":12,"actionType":3,"pdId":1,"skuPdId":4,"warehouseType":4,"quantity":10}
                """), JSON.parseObject("""
                {"requestedMovementDetailId":22,"mapId":701,"migrationBatchId":900,
                 "migrationSourceTable":"wms_inv_obd_record","migrationSourcePrimaryKey":"122",
                 "movementId":21,"movementDetailId":22,"actionType":9,"pdId":1,"skuPdId":4,"warehouseType":4,"quantity":3}
                """)));
        snapshot.put("settlements", List.of(inbound));
        snapshot.put("layers", List.of(layer));
        return snapshot;
    }

    @Test
    void unrelatedLayerDoesNotChangeUniqueSourceEvidenceSelection() {
        JSONObject snapshot = snapshot();
        JSONObject specialized = new JSONObject(snapshot.getJSONArray("layers").getJSONObject(0));
        specialized.put("id", 601);
        specialized.put("costScopeType", 1);
        specialized.put("orderType", 135);
        specialized.put("orderId", 88);
        specialized.put("orderLineId", 77);
        snapshot.getJSONArray("layers").add(specialized);
        var first = planner.plan(snapshot, 30L);
        assertEquals(6, first.getResult().getStatus());
        assertEquals(1, first.getIssues().size());
        snapshot.getJSONObject("target").put("payload", first.getEvidenceUpdates().get(0).get("newPayload"));
        var repeat = planner.plan(snapshot, 30L);
        assertEquals(2, repeat.getResult().getStatus());
        assertTrue(repeat.getEvidenceUpdates().isEmpty());
        assertTrue(repeat.getIssues().isEmpty());
    }

    @Test
    void missingFullCandidateReportsRelatedLayerActualConflicts() {
        JSONObject snapshot = snapshot();
        JSONObject layer = snapshot.getJSONArray("layers").getJSONObject(0);
        layer.put("orderId", 88);
        layer.put("movementDetailId", 999);
        var plan = planner.plan(snapshot, 30L);
        assertEquals(3, plan.getResult().getStatus());
        assertTrue(plan.getIssues().stream().anyMatch(row -> "orderId".equals(row.getString("field"))
                && row.getLongValue("sourceId") == 600 && row.getLongValue("sourceValue") == 88));
        assertTrue(plan.getIssues().stream().anyMatch(row -> "movementDetailId".equals(row.getString("field"))
                && row.getLongValue("sourceValue") == 999));
        assertTrue(plan.getEvidenceUpdates().isEmpty());
    }

    @Test
    void allSlicesReportMissingHistoricalFieldsWithoutPartialUpdates() {
        JSONObject snapshot = snapshot();
        JSONObject payload = JSON.parseObject(snapshot.getJSONObject("target").getString("payload"));
        JSONObject first = payload.getJSONArray("fifoLayers").getJSONObject(0);
        first.remove("oldVersion");
        first.remove("oldAmount");
        JSONObject second = new JSONObject(first);
        second.put("layerSettlementId", 501);
        second.remove("newQuantity");
        payload.getJSONArray("fifoLayers").add(second);
        snapshot.getJSONObject("target").put("payload", payload.toJSONString());
        var plan = planner.plan(snapshot, 30L);
        assertEquals(3, plan.getResult().getStatus());
        for (String field : List.of("oldVersion", "oldAmount")) {
            assertTrue(plan.getIssues().stream().anyMatch(row -> row.getLongValue("sourceId") == 500
                    && field.equals(row.getString("field"))));
        }
        assertTrue(plan.getIssues().stream().anyMatch(row -> row.getLongValue("sourceId") == 501
                && "newQuantity".equals(row.getString("field"))));
        assertTrue(plan.getEvidenceUpdates().isEmpty());
    }

    @Test
    void conflictingFrozenFactWithSameKeyCannotBeHiddenByOneMatchingFact() {
        JSONObject snapshot = snapshot();
        JSONObject conflict = new JSONObject(snapshot.getJSONArray("facts").getJSONObject(0));
        conflict.put("quantity", 11);
        snapshot.put("facts", List.of(snapshot.getJSONArray("facts").getJSONObject(0), conflict,
                snapshot.getJSONArray("facts").getJSONObject(1)));
        var plan = planner.plan(snapshot, 30L);
        assertEquals("HISTORICAL_CURRENT_GENERATION_SOURCE_UNPROVEN", plan.getResult().getReasonCode());
        assertTrue(plan.getIssues().stream().anyMatch(row ->
                "HISTORICAL_FROZEN_INBOUND_FACT_MISSING_OR_CONFLICT".equals(row.getString("code"))));
        assertTrue(plan.getEvidenceUpdates().isEmpty());
    }

    @Test
    void malformedSliceNumberEscapesInsteadOfBecomingCertainBusinessBlock() {
        JSONObject snapshot = snapshot();
        JSONObject payload = JSON.parseObject(snapshot.getJSONObject("target").getString("payload"));
        payload.getJSONArray("fifoLayers").getJSONObject(0).put("quantity", "not-a-number");
        snapshot.getJSONObject("target").put("payload", payload.toJSONString());
        RuntimeException error = assertThrows(RuntimeException.class, () -> planner.plan(snapshot, 30L));
        assertFalse(String.valueOf(error.getMessage()).matches("HISTORICAL_[A-Z0-9_]+"));
    }

    @Test
    void publicOriginCannotAuthorizeHistoricalSpecialSettlement() {
        JSONObject snapshot = snapshot();
        for (JSONObject row : List.of(snapshot.getJSONObject("target"), snapshot.getJSONArray("settlements").getJSONObject(0))) {
            row.put("costScopeType", 1);
            row.put("orderType", 13);
            row.put("orderId", 88);
            row.put("orderLineId", 77);
        }
        var plan = planner.plan(snapshot, 30L);
        assertEquals(3, plan.getResult().getStatus());
        assertTrue(plan.getIssues().stream().anyMatch(row -> "HISTORICAL_ORIGINAL_INBOUND_SCOPE_CONFLICT".equals(row.getString("code"))
                && "costScopeType".equals(row.getString("field"))));
        assertTrue(plan.getEvidenceUpdates().isEmpty());
    }

    @Test
    void missingOrAmbiguousHistoricalOriginCannotUseExistingSpecialIdentityAsProof() {
        for (boolean ambiguous : List.of(false, true)) {
            JSONObject snapshot = snapshot();
            if (ambiguous) {
                snapshot.getJSONArray("origins").add(new JSONObject(snapshot.getJSONArray("origins").getJSONObject(0)));
            } else {
                snapshot.put("origins", List.of());
            }
            var plan = planner.plan(snapshot, 30L);
            assertEquals(3, plan.getResult().getStatus());
            assertTrue(plan.getIssues().stream().anyMatch(row ->
                    "HISTORICAL_ORIGINAL_INBOUND_IDENTITY_UNPROVEN".equals(row.getString("code"))));
            assertTrue(plan.getEvidenceUpdates().isEmpty());
        }
    }

    @Test
    void originalSpecialOrderCanRepairHistoricalEvidence() {
        JSONObject snapshot = snapshot();
        for (JSONObject row : List.of(snapshot.getJSONObject("target"), snapshot.getJSONArray("settlements").getJSONObject(0),
                snapshot.getJSONArray("layers").getJSONObject(0), snapshot.getJSONArray("origins").getJSONObject(0))) {
            row.put("costScopeType", 1);
            row.put("orderType", 13);
            row.put("orderId", 88);
            row.put("orderLineId", 77);
        }
        var plan = planner.plan(snapshot, 30L);
        assertEquals(6, plan.getResult().getStatus());
        assertEquals(1, plan.getEvidenceUpdates().size());
    }

    @Test
    void collectsEveryFrozenFactAndIndependentSliceFailure() {
        JSONObject snapshot = snapshot();
        JSONObject fact = snapshot.getJSONArray("facts").getJSONObject(0);
        fact.put("pdId", 99);
        fact.put("inventoryMovementId", 111);
        fact.put("quantity", 12);
        JSONObject payload = JSON.parseObject(snapshot.getJSONObject("target").getString("payload"));
        JSONObject missing = new JSONObject(payload.getJSONArray("fifoLayers").getJSONObject(0));
        missing.put("layerSettlementId", 999);
        payload.getJSONArray("fifoLayers").add(missing);
        snapshot.getJSONObject("target").put("payload", payload.toJSONString());
        var plan = planner.plan(snapshot, 30L);
        assertEquals(3, plan.getResult().getStatus());
        for (String field : List.of("pdId", "inventoryMovementId", "quantity")) {
            assertTrue(plan.getIssues().stream().anyMatch(row -> "MIG-COST-12".equals(row.getString("sourceId"))
                    && field.equals(row.getString("field"))));
        }
        assertTrue(plan.getIssues().stream().anyMatch(row -> "layerSettlementId".equals(row.getString("field"))
                && row.getLongValue("sourceId") == 999));
        assertTrue(plan.getEvidenceUpdates().isEmpty());
    }
}
