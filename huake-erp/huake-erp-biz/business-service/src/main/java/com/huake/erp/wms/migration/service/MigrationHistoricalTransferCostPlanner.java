package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 证明同成本维度历史调拨已成对完成，避免把中性转仓出库再次作为待结转需求。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Slf4j
@Service
public class MigrationHistoricalTransferCostPlanner {

    /**
     * 仅抵扣两端均不入成本账的公共调拨；原事实和所有重复候选完整保留。
     *
     * @param group 真实实收、归属、出库、原调拨关联和双账
     * @return 原调出归属已完成的中性数量；缺证不抵扣
     */
    public Map<Long, BigDecimal> neutralQuantities(JSONObject group) {
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        for (JSONObject pair : neutralPairs(group)) {
            result.merge(pair.getLong("sourceOwnershipId"), pair.getBigDecimal("quantity"), BigDecimal::add);
        }
        log.debug("历史中性调拨需求核实 target={} ownerships={}", group.get("targetId"), result.size());
        return result;
    }

    /**
     * 返回逐对证明的公共调拨及真实两端身份，供成本完整组识别实物迁移链。
     *
     * @param group 保留全部重复候选、双账与逆向引用的完整原组
     * @return 既未记成本账又未冲销的同维度调拨；不修改原始证据
     */
    public List<JSONObject> neutralPairs(JSONObject group) {
        log.debug("开始核实历史中性调拨成对来源 target={}", group.get("targetId"));
        // 1. 保留完整候选并核对原单、原行和真实出入库，重复或已冲销事实不予认可。
        List<JSONObject> result = new ArrayList<>();
        Map<Long, List<JSONObject>> pairs = rows(group, "transferPairs").stream()
                .collect(Collectors.groupingBy(row -> row.getLong("ibdId")));
        Map<Long, Long> uses = rows(group, "transferPairs").stream().collect(Collectors.groupingBy(
                row -> row.getLong("obdId"), Collectors.counting()));
        for (List<JSONObject> candidates : pairs.values()) {
            if (candidates.size() != 1) {
                continue;
            }
            JSONObject pair = candidates.get(0);
            if (uses.get(pair.getLong("obdId")) != 1 || !legacyPair(group, pair)) {
                continue;
            }
            List<JSONObject> origins = rows(group, "origins").stream()
                    .filter(row -> same(row.get("legacyIbdId"), pair.get("ibdId"))).toList();
            List<JSONObject> outbounds = rows(group, "outbounds").stream().filter(row ->
                    "wms_inv_obd_record".equals(row.getString("sourceTable"))
                            && same(row.get("sourcePrimaryKey"), pair.get("obdId"))).toList();
            if (origins.size() != 1 || outbounds.size() != 1 || !physicalPair(group, pair, origins.get(0), outbounds.get(0))) {
                continue;
            }
            JSONObject outbound = outbounds.get(0);
            boolean costed = rows(group, "settlements").stream().anyMatch(row ->
                    same(row.get("movementDetailId"), outbound.get("movementDetailId"))
                            || same(row.get("movementDetailId"), origins.get(0).get("receiptMovementDetailId")));
            List<JSONObject> owners = rows(group, "ownerships").stream()
                    .filter(row -> same(row.get("ownershipId"), outbound.get("ownershipId"))).toList();
            boolean reversed = rows(group, "outbounds").stream().anyMatch(row ->
                    same(row.get("originalOutboundId"), outbound.get("outboundId")));
            if (!costed && !reversed && owners.size() == 1 && Objects.equals(owners.get(0).getInteger("ownershipType"), 0)
                    && rows(group, "origins").stream().filter(row ->
                    same(row.get("receiptMovementDetailId"), owners.get(0).get("receiptMovementDetailId"))
                            && same(row.get("legacyIbdId"), pair.get("originalIbdId"))
                            && Objects.equals(row.getInteger("originStatus"), 0)
                            && Objects.equals(row.getInteger("costScopeType"), 0)).count() == 1) {
                // 2. 只返回已证明的两端身份，原始载荷不变，数量汇总与链路覆盖由调用方处理。
                JSONObject proven = new JSONObject(pair);
                proven.put("sourceOwnershipId", outbound.get("ownershipId"));
                proven.put("sourceReceiptMovementDetailId", owners.get(0).get("receiptMovementDetailId"));
                proven.put("receiptMovementDetailId", origins.get(0).get("receiptMovementDetailId"));
                proven.put("outboundId", outbound.get("outboundId"));
                proven.put("migrationBatchId", outbound.get("migrationBatchId"));
                result.add(proven);
            }
        }
        log.debug("历史中性调拨成对核实 target={} pairs={}", group.get("targetId"), result.size());
        return result;
    }

    private boolean legacyPair(JSONObject group, JSONObject pair) {
        return List.of("tenantId", "orgId", "pdId", "skuPdId").stream().allMatch(field -> same(group.get(field), pair.get(field)))
                && Objects.equals(pair.getInteger("inboundStatus"), 3) && Objects.equals(pair.getInteger("outboundStatus"), 3)
                && Objects.equals(pair.getInteger("inboundRecordStatus"), 0)
                && Objects.equals(pair.getInteger("outboundRecordStatus"), 0)
                && pair.get("inboundRushBackTime") == null && pair.get("outboundRushBackTime") == null
                && pair.getBigDecimal("quantity") != null && pair.getBigDecimal("quantity").signum() > 0
                && List.of("outboundQuantity", "inboundLineQuantity", "outboundLineQuantity").stream()
                .allMatch(field -> same(pair.get("quantity"), pair.get(field)))
                && same(pair.get("sourceDetailId"), pair.get("outboundLineId"))
                && same(pair.get("outboundBillId"), pair.get("sourceOutboundBillId"))
                && pair.getDate("outboundAt") != null && pair.getDate("inboundAt") != null
                && !pair.getDate("outboundAt").after(pair.getDate("inboundAt"));
    }

    private boolean physicalPair(JSONObject group, JSONObject pair, JSONObject origin, JSONObject outbound) {
        return Objects.equals(origin.getInteger("originStatus"), 0) && Objects.equals(origin.getInteger("costScopeType"), 0)
                && Objects.equals(origin.getInteger("inboundBillType"), 21) && Objects.equals(outbound.getInteger("actionType"), 9)
                && same(origin.get("inboundBillId"), pair.get("inboundBillId"))
                && same(origin.get("inboundBillLineId"), pair.get("inboundLineId"))
                && same(origin.get("warehouseId"), pair.get("inboundWarehouseId"))
                && same(origin.get("positionId"), pair.get("inboundPositionId"))
                && same(origin.get("quantity"), pair.get("quantity")) && same(outbound.get("quantity"), pair.get("quantity"))
                && same(origin.get("migrationBatchId"), outbound.get("migrationBatchId"))
                && List.of("pdId", "skuPdId", "warehouseType").stream().allMatch(field ->
                same(group.get(field), origin.get(field)) && same(group.get(field), outbound.get(field)))
                && rows(group, "ownerships").stream().filter(row ->
                same(row.get("receiptMovementDetailId"), origin.get("receiptMovementDetailId"))).count() == 1;
    }

    private boolean same(Object left, Object right) {
        return left != null && right != null && new BigDecimal(left.toString()).compareTo(new BigDecimal(right.toString())) == 0;
    }

    private List<JSONObject> rows(JSONObject group, String field) {
        return group.getJSONArray(field) == null ? List.of() : group.getJSONArray(field).toJavaList(JSONObject.class);
    }
}
