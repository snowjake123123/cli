package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * 从完整未收调拨及冻结证据生成在途仓别纠正，不改变冻结原文或任何库存量额。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
public final class MigrationTransitIdentityRepairPlanner {
    private static final MigrationPendingTransferCostProof PENDING_PROOF = new MigrationPendingTransferCostProof();

    private MigrationTransitIdentityRepairPlanner() {
    }

    /**
     * 仅修复迁移冻结仓别为1、原单与原实收唯一证明为其他仓别的完整未收调拨。
     *
     * @param group 完整原始组，调用过程不修改原像
     * @return 按原候选顺序生成的完整CAS写集；缺证候选留给原成本校验阻塞
     */
    public static List<Map<String, Object>> updates(JSONObject group) {
        List<Map<String, Object>> updates = new ArrayList<>();
        if (group.getInteger("warehouseType") == null || group.getInteger("warehouseType") <= 1) {
            return updates;
        }
        for (JSONObject transit : rows(group, "transferTransits")) {
            if (!same(transit.get("warehouseType"), 1) || !same(transit.get("movementWarehouseType"), 1)
                    || !frozen(group, transit) || rows(group, "transferTransits").stream()
                    .filter(row -> same(row.get("transitId"), transit.get("transitId"))).count() != 1) {
                continue;
            }
            JSONObject source = unique(rows(group, "pendingTransfers"), row -> same(row.get("outboundBillId"), transit.get("billId"))
                    && same(row.get("outboundLineId"), transit.get("lineId")));
            JSONObject outbound = source == null ? null : unique(rows(group, "outbounds"), row ->
                    "wms_inv_obd_record".equals(row.getString("sourceTable")) && same(row.get("sourcePrimaryKey"), source.get("obdId")));
            if (source == null || outbound == null) {
                continue;
            }
            JSONObject update = command(group, transit, source, outbound);
            JSONObject corrected = correctedView(group, List.of(update), false);
            boolean proven = PENDING_PROOF.neutralOutbounds(corrected).stream()
                    .anyMatch(row -> same(row.get("transitId"), transit.get("transitId"))
                            && same(row.get("outboundId"), outbound.get("outboundId")));
            if (proven) {
                updates.add(update);
            }
        }
        return updates;
    }

    /**
     * 创建只纠正两处仓别的计算视图，原before与原冻结证据保持不变。
     *
     * @param group 原始完整组
     * @param updates 已证明的完整写集
     * @param advanceVersions 是否生成提交后的双版本
     * @return 独立深拷贝；验后视图仅对已纠正的两行各推进一个版本
     */
    public static JSONObject correctedView(JSONObject group, List<? extends Map<String, Object>> updates, boolean advanceVersions) {
        JSONObject result = JSON.parseObject(group.toJSONString());
        for (Map<String, Object> row : updates) {
            JSONObject update = new JSONObject(row);
            JSONObject transit = unique(rows(result, "transferTransits"), value -> same(value.get("transitId"), update.get("transitId"))
                    && same(value.get("movementDetailId"), update.get("movementDetailId")) && same(value.get("mapId"), update.get("mapId")));
            if (transit == null) {
                throw new IllegalArgumentException("COST_SCOPE_HISTORY_TRANSFER_UNPROVEN");
            }
            transit.put("warehouseType", update.get("newWarehouseType"));
            transit.put("movementWarehouseType", update.get("newWarehouseType"));
            if (advanceVersions) {
                transit.put("version", Math.addExact(update.getLong("oldTransitVersion"), 1));
                transit.put("movementDetailVersion", Math.addExact(update.getLong("oldMovementDetailVersion"), 1));
            }
        }
        return result;
    }

    private static boolean frozen(JSONObject group, JSONObject transit) {
        JSONObject proof = transit.getJSONObject("identitySourceProof");
        JSONObject frozen = proof == null ? null : proof.getJSONObject("sourceRecord");
        if (frozen == null || !Boolean.TRUE.equals(proof.getBoolean("verified"))
                || !Boolean.TRUE.equals(proof.getBoolean("recordMatches"))
                || !same(proof.get("operationStatus"), 2)
                || !Objects.equals(proof.getString("payloadDigest"), proof.getString("actualPayloadDigest"))
                || proof.getString("payloadDigest") == null
                || transit.getLong("version") == null || transit.getLongValue("version") < 0
                || transit.getLong("movementDetailVersion") == null || transit.getLongValue("movementDetailVersion") < 0
                || transit.getLongValue("migrationDetailId") <= 0 || transit.getLongValue("mapId") <= 0
                || transit.getString("sourcePayloadDigest") == null
                || !transit.getString("sourcePayloadDigest").matches("[0-9a-f]{64}")
                || !Objects.equals(frozen.getString("recordDigest"), transit.getString("sourcePayloadDigest"))
                || List.of("recordDigest", "actualRecordDigest", "detailDigest", "movementDigest", "operationDigest").stream()
                .anyMatch(field -> !Objects.equals(proof.getString(field), transit.getString("sourcePayloadDigest")))) {
            return false;
        }
        JSONObject line = frozen.getJSONObject("sourceLine");
        JSONObject bill = frozen.getJSONObject("sourceBill");
        return line != null && bill != null && same(frozen.get("warehouseType"), 1)
                && same(frozen.get("tenantId"), group.get("tenantId")) && same(frozen.get("orgId"), group.get("orgId"))
                && same(line.get("pdId"), group.get("pdId")) && same(line.get("skuPdId"), group.get("skuPdId"))
                && same(line.get("lineId"), transit.get("lineId")) && same(bill.get("orderId"), transit.get("billId"))
                && same(bill.get("orderType"), 20) && same(bill.get("status"), 3)
                && same(line.get("quantity"), transit.get("formedQuantity"))
                && same(frozen.get("formedQuantity"), transit.get("formedQuantity"))
                && same(frozen.get("remainingQuantity"), transit.get("remainingQuantity"))
                && same(frozen.get("receivedQuantity"), 0) && same(frozen.get("grossReceivedQuantity"), 0)
                && "NO_IBD".equals(frozen.getString("downstreamInboundStatus"))
                && frozen.getJSONArray("downstreamInboundBills") != null && frozen.getJSONArray("downstreamInboundBills").isEmpty()
                && "wms_transfer_out_product_detail".equals(frozen.getString("sourceTable"))
                && same(frozen.get("sourcePrimaryKey"), transit.get("sourcePrimaryKey"))
                && Objects.equals(frozen.getString("sourceSubKey"), transit.getString("sourceSubKey"));
    }

    private static JSONObject command(JSONObject group, JSONObject transit, JSONObject source, JSONObject outbound) {
        JSONObject result = new JSONObject();
        for (String field : List.of("transitId", "movementId", "movementDetailId", "mapId", "migrationDetailId",
                "migrationBatchId", "sourcePayloadDigest", "pdId", "skuPdId", "billId", "lineId")) {
            result.put(field, transit.get(field));
        }
        result.put("quantity", source.get("quantity"));
        result.put("oldWarehouseType", transit.get("warehouseType"));
        result.put("newWarehouseType", group.get("warehouseType"));
        result.put("oldTransitVersion", transit.get("version"));
        result.put("oldMovementDetailVersion", transit.get("movementDetailVersion"));
        result.put("sourceOutboundId", outbound.get("outboundId"));
        result.put("sourceOutboundMovementDetailId", outbound.get("movementDetailId"));
        result.put("sourceReceiptMovementDetailId", outbound.get("receiptMovementDetailId"));
        result.put("sourceObdId", source.get("obdId"));
        result.put("sourceIbdId", source.get("originalIbdId"));
        result.put("sourceWarehouseId", transit.get("sourceWarehouseId"));
        result.put("destinationWarehouseId", transit.get("destinationWarehouseId"));
        result.put("provenSourceWarehouseId", source.get("sourceWarehouseId"));
        result.put("provenDestinationWarehouseId", source.get("destinationWarehouseId"));
        return result;
    }

    private static JSONObject unique(List<JSONObject> values, Predicate<JSONObject> predicate) {
        List<JSONObject> matches = values.stream().filter(predicate).toList();
        return matches.size() == 1 ? matches.get(0) : null;
    }

    private static List<JSONObject> rows(JSONObject group, String field) {
        return group.getJSONArray(field) == null ? List.of() : group.getJSONArray(field).toJavaList(JSONObject.class);
    }

    private static boolean same(Object left, Object right) {
        return left != null && right != null && new BigDecimal(left.toString()).compareTo(new BigDecimal(right.toString())) == 0;
    }
}
