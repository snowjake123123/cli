package com.huake.erp.wms.service.inv;

import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.wms.entity.WmsOutboundCostAdjustment;
import com.huake.erp.wms.migration.service.MigrationDigestService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 展示成本审计计算，不由业务展示金额反推库存成本错误。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class OutboundCostAuditPlanner {

    private final MigrationDigestService digestService;

    /**
     * 基于完整单 SKU 的有效 OBD 建立历史差异基线。
     *
     * @param document 业务行及单头原文
     * @param outbounds 同单 SKU 的全部有效旧 OBD
     * @return 无差异返回空；有差异返回非人工事件基线
     */
    public WmsOutboundCostAdjustment historical(Map<String, Object> document,
                                               List<Map<String, Object>> outbounds) {
        // 1. 核验完整业务身份与数量属性，再按唯一原 OBD 逐项聚合。
        JSONObject source = new JSONObject(document);
        validateDocument(source);
        BigDecimal normal = source.getBigDecimal("normalQuantity");
        BigDecimal gift = source.getBigDecimal("giveawayQuantity");
        if (normal.signum() > 0 && gift.signum() > 0) {
            return historicalGroup(List.of(document), outbounds);
        }
        int quantityType = gift.signum() > 0 ? 1 : 0;
        WmsOutboundCostAdjustment row = base(source, quantityType);
        require(row.getQuantity().signum() > 0 && !outbounds.isEmpty(), "REPAIR_DISPLAY_COST_SOURCE_MISSING");
        BigDecimal quantity = BigDecimal.ZERO;
        BigDecimal amount = BigDecimal.ZERO;
        HashSet<Long> ids = new HashSet<>();
        for (Map<String, Object> value : outbounds) {
            JSONObject outbound = new JSONObject(value);
            validateOutbound(source, outbound);
            require(ids.add(outbound.getLong("obdId")), "REPAIR_DISPLAY_COST_SOURCE_DUPLICATE");
            quantity = quantity.add(outbound.getBigDecimal("quantity"));
            amount = amount.add(outbound.getBigDecimal("amount"));
        }
        require(quantity.compareTo(row.getQuantity()) == 0, "REPAIR_DISPLAY_COST_QUANTITY_UNPROVEN");
        BigDecimal report = source.getBigDecimal(quantityType == 0 ? "reportAmount" : "giveawayAmount");
        require(report != null, "REPAIR_DISPLAY_COST_REPORT_AMOUNT_UNPROVEN");
        if (report.compareTo(amount) == 0) {
            return null;
        }
        // 2. 只保存可证的原文与观测基线，不把未知历史前价和币种补为默认值。
        JSONObject evidence = evidence(source);
        evidence.put("legacyOutbounds", outbounds);
        evidence.put("systemAmountSource", 1);
        evidence.put("methodSource", 0);
        evidence.put("currencySource", 0);
        // 仅记录数值差；无同币种证据时不能把它当作财务差额或改价金额。
        evidence.put("unqualifiedNumericDifference", report.subtract(amount));
        evidence.put("unprovenFields", List.of("costMethod", "currency", "actualPreviousPrice", "actualChangeTime"));
        evidence.put("actorSource", 1);
        LocalDateTime effectiveAt = source.getLocalDateTime("submitDate");
        evidence.put("effectiveTimeSource", effectiveAt == null ? 2 : 1);
        if (effectiveAt == null) {
            effectiveAt = source.getLocalDateTime("sourceUpdatedAt");
        }
        require(effectiveAt != null && source.getLong("sourceModifiedBy") != null,
                "REPAIR_DISPLAY_COST_METADATA_MISSING");
        row.setAdjustmentType(3);
        row.setSystemAmount(amount);
        row.setSystemUnitCost(amount.divide(quantity, 6, RoundingMode.HALF_UP));
        row.setAfterReportUnitCost(source.getBigDecimal(quantityType == 0 ? "reportUnitCost" : "giveawayUnitCost"));
        row.setAfterReportAmount(report);
        row.setSourceModifiedBy(source.getLong("sourceModifiedBy"));
        row.setEffectiveAt(effectiveAt);
        row.setAdjustmentReason("历史展示与旧OBD差异基线；非已恢复的人工操作，不修订库存量额");
        seal(row, "BASELINE:1:" + row.getOutboundSkuLineId() + ":" + quantityType, evidence);
        return row;
    }

    /**
     * 按完整单同 SKU 比较总量总额；多业务行或正常赠品混合时不推测单行分摊。
     *
     * @param documents 同单同产品同 SKU 的全部有效业务行
     * @param outbounds 对应完整有效旧 OBD
     * @return 总额相同返回空；真实数值差异返回明确聚合基线
     */
    public WmsOutboundCostAdjustment historicalGroup(List<Map<String, Object>> documents,
                                                      List<Map<String, Object>> outbounds) {
        require(!documents.isEmpty(), "REPAIR_DISPLAY_COST_SOURCE_MISSING");
        JSONObject first = new JSONObject(documents.get(0));
        validateDocument(first);
        if (documents.size() == 1 && (first.getBigDecimal("normalQuantity").signum() == 0
                || first.getBigDecimal("giveawayQuantity").signum() == 0)) {
            return historical(first, outbounds);
        }
        // 1. 成员身份、行主键、数量及单头元数据都须完整一致；不按比例分摊旧 OBD。
        BigDecimal quantity = BigDecimal.ZERO;
        BigDecimal report = BigDecimal.ZERO;
        boolean reportKnown = true;
        HashSet<Long> lineIds = new HashSet<>();
        for (Map<String, Object> document : documents) {
            JSONObject source = new JSONObject(document);
            validateDocument(source);
            for (String field : List.of("billId", "pdId", "skuPdId", "tenantId", "orgId")) {
                require(Objects.equals(first.getLong(field), source.getLong(field)), "REPAIR_DISPLAY_COST_IDENTITY_UNPROVEN");
            }
            for (String field : List.of("sourceModifiedBy", "submitDate", "sourceUpdatedAt")) {
                require(Objects.equals(first.getString(field), source.getString(field)), "REPAIR_DISPLAY_COST_METADATA_MISSING");
            }
            require(lineIds.add(source.getLong("skuLineId")), "REPAIR_DISPLAY_COST_SOURCE_DUPLICATE");
            quantity = quantity.add(source.getBigDecimal("totalQuantity"));
            for (String prefix : List.of("normal", "giveaway")) {
                BigDecimal value = source.getBigDecimal(prefix.equals("normal") ? "reportAmount" : "giveawayAmount");
                if (value != null) {
                    report = report.add(value);
                } else if (source.getBigDecimal(prefix + "Quantity").signum() > 0) {
                    reportKnown = false;
                }
            }
        }
        BigDecimal outboundQuantity = BigDecimal.ZERO;
        BigDecimal amount = BigDecimal.ZERO;
        HashSet<Long> outboundIds = new HashSet<>();
        for (Map<String, Object> value : outbounds) {
            JSONObject outbound = new JSONObject(value);
            validateOutbound(first, outbound);
            require(outboundIds.add(outbound.getLong("obdId")), "REPAIR_DISPLAY_COST_SOURCE_DUPLICATE");
            outboundQuantity = outboundQuantity.add(outbound.getBigDecimal("quantity"));
            amount = amount.add(outbound.getBigDecimal("amount"));
        }
        require(quantity.signum() > 0 && !outbounds.isEmpty(), "REPAIR_DISPLAY_COST_SOURCE_MISSING");
        require(quantity.compareTo(outboundQuantity) == 0, "REPAIR_DISPLAY_COST_QUANTITY_UNPROVEN");
        require(reportKnown, "REPAIR_DISPLAY_COST_REPORT_AMOUNT_UNPROVEN");
        if (report.compareTo(amount) == 0) {
            return null;
        }
        // 2. 聚合记录不填写任意成员行ID或推测展示单价；原成员和全部OBD留在证据中。
        WmsOutboundCostAdjustment row = base(first, 2);
        row.setOutboundBillLineId(null);
        row.setOutboundSkuLineId(null);
        row.setQuantity(quantity);
        row.setAdjustmentType(3);
        row.setSystemAmount(amount);
        row.setSystemUnitCost(amount.divide(quantity, 6, RoundingMode.HALF_UP));
        row.setAfterReportAmount(report);
        row.setSourceModifiedBy(first.getLong("sourceModifiedBy"));
        LocalDateTime effectiveAt = first.getLocalDateTime("submitDate");
        row.setEffectiveAt(effectiveAt == null ? first.getLocalDateTime("sourceUpdatedAt") : effectiveAt);
        require(row.getEffectiveAt() != null && row.getSourceModifiedBy() != null, "REPAIR_DISPLAY_COST_METADATA_MISSING");
        row.setAdjustmentReason("历史整单同SKU聚合差异基线；未分摊到业务行或正常赠品，不修订库存量额");
        JSONObject evidence = new JSONObject();
        evidence.put("schemaVersion", 2);
        evidence.put("aggregationType", 1);
        evidence.put("documents", documents);
        evidence.put("legacyOutbounds", outbounds);
        evidence.put("systemAmountSource", 1);
        evidence.put("methodSource", 0);
        evidence.put("currencySource", 0);
        evidence.put("actorSource", 1);
        evidence.put("effectiveTimeSource", effectiveAt == null ? 2 : 1);
        evidence.put("unqualifiedNumericDifference", report.subtract(amount));
        evidence.put("unprovenFields", List.of("costMethod", "currency", "actualPreviousPrice", "actualChangeTime",
                "businessLineAmountAllocation", "normalGiveawayAmountAllocation"));
        seal(row, "BASELINE:2:" + row.getOutboundBillId() + ":" + row.getSkuPdId(), evidence);
        return row;
    }

    /**
     * 为本次实际改价建立真实前后快照；不推定旧单选用方法或展示币种。
     *
     * @param document 写入前业务原文
     * @param updated 实际准备落库的展示价格
     * @param operatorId 当前实际操作人
     * @param occurredAt 当前操作时间
     * @return 发生变化的正常、赠品审计
     */
    public List<WmsOutboundCostAdjustment> manual(Map<String, Object> document, Map<String, Object> updated,
                                                 Long operatorId, LocalDateTime occurredAt) {
        // 1. 从实际业务前像验证身份及数量，保留正常和赠品各自保存值。
        JSONObject before = new JSONObject(document);
        JSONObject after = new JSONObject(updated);
        validateDocument(before);
        List<WmsOutboundCostAdjustment> records = new ArrayList<>();
        // 2. 仅为实际变化的数量属性生成事件，同值重试不制造记录。
        for (int type = 0; type <= 1; type++) {
            String priceField = type == 0 ? "reportUnitCost" : "giveawayUnitCost";
            String amountField = type == 0 ? "reportAmount" : "giveawayAmount";
            if (same(before.getBigDecimal(priceField), after.getBigDecimal(priceField))
                    && same(before.getBigDecimal(amountField), after.getBigDecimal(amountField))) {
                continue;
            }
            WmsOutboundCostAdjustment row = base(before, type);
            row.setAdjustmentType(0);
            row.setBeforeReportUnitCost(before.getBigDecimal(priceField));
            row.setBeforeReportAmount(before.getBigDecimal(amountField));
            row.setAfterReportUnitCost(after.getBigDecimal(priceField));
            row.setAfterReportAmount(after.getBigDecimal(amountField));
            require(row.getAfterReportUnitCost() != null,
                    "REPAIR_DISPLAY_COST_SOURCE_MISSING");
            if (row.getBeforeReportAmount() != null && row.getAfterReportAmount() != null) {
                row.setAdjustmentAmount(row.getAfterReportAmount().subtract(row.getBeforeReportAmount()));
            }
            row.setSourceModifiedBy(operatorId);
            row.setEffectiveAt(occurredAt);
            row.setAdjustmentReason("完成出库后修改业务展示成本；库存OBD、结转、层池不变");
            JSONObject evidence = evidence(before);
            evidence.put("after", after);
            evidence.put("actorSource", 2);
            evidence.put("effectiveTimeSource", 3);
            evidence.put("operatorId", operatorId);
            evidence.put("occurredAt", occurredAt);
            evidence.put("systemAmountSource", 0);
            evidence.put("methodSource", 0);
            evidence.put("currencySource", 0);
            evidence.put("unprovenFields", List.of("costMethod", "currency", "systemAmountByQuantityType"));
            seal(row, "MANUAL:1:" + row.getOutboundSkuLineId() + ":" + before.getLong("adjustmentVersion")
                    + ":" + type, evidence);
            records.add(row);
        }
        return records;
    }

    /**
     * 检查业务来源完整身份、正常及赠品数量，不将 NULL 当作零。
     *
     * @param source 数据库业务原文
     */
    public void validateDocument(JSONObject source) {
        for (String field : List.of("billId", "productLineId", "skuLineId", "pdId", "skuPdId", "tenantId", "orgId")) {
            require(JHLongUtil.isNotNullOrZero(source.getLong(field)), "REPAIR_DISPLAY_COST_IDENTITY_UNPROVEN");
        }
        require(Objects.equals(source.getInteger("billStatus"), 3)
                && Objects.equals(source.getInteger("deleteFlag"), 0), "REPAIR_DISPLAY_COST_DOCUMENT_INVALID");
        for (String field : List.of("productTenantId", "spuTenantId", "skuTenantId")) {
            require(Objects.equals(source.getLong("tenantId"), source.getLong(field)),
                    "REPAIR_DISPLAY_COST_IDENTITY_UNPROVEN");
        }
        for (String field : List.of("totalQuantity", "normalQuantity", "giveawayQuantity")) {
            require(source.getBigDecimal(field) != null && source.getBigDecimal(field).signum() >= 0,
                    "REPAIR_DISPLAY_COST_QUANTITY_UNPROVEN");
        }
        require(source.getBigDecimal("normalQuantity").add(source.getBigDecimal("giveawayQuantity"))
                .compareTo(source.getBigDecimal("totalQuantity")) == 0, "REPAIR_DISPLAY_COST_QUANTITY_UNPROVEN");
        require(source.getLong("adjustmentVersion") != null && source.getLong("adjustmentVersion") >= 0,
                "REPAIR_DISPLAY_COST_SOURCE_MISSING");
    }

    private void validateOutbound(JSONObject source, JSONObject outbound) {
        for (String field : List.of("billId", "pdId", "skuPdId")) {
            require(Objects.equals(source.getLong(field), outbound.getLong(field)),
                    "REPAIR_DISPLAY_COST_IDENTITY_UNPROVEN");
        }
        for (String field : List.of("relationTenantId", "inventoryTenantId", "outboundTenantId")) {
            require(Objects.equals(source.getLong("tenantId"), outbound.getLong(field)),
                    "REPAIR_DISPLAY_COST_IDENTITY_UNPROVEN");
        }
        require(Objects.equals(source.getLong("orgId"), outbound.getLong("relationOrgId"))
                && Objects.equals(source.getLong("orgId"), outbound.getLong("inventoryOrgId")),
                "REPAIR_DISPLAY_COST_IDENTITY_UNPROVEN");
        require(JHLongUtil.isNotNullOrZero(outbound.getLong("obdId"))
                && outbound.getBigDecimal("quantity") != null && outbound.getBigDecimal("quantity").signum() > 0
                && outbound.getBigDecimal("amount") != null && Objects.equals(outbound.getInteger("recordStatus"), 0),
                "REPAIR_DISPLAY_COST_SOURCE_MISSING");
    }

    private WmsOutboundCostAdjustment base(JSONObject source, int type) {
        WmsOutboundCostAdjustment row = new WmsOutboundCostAdjustment();
        row.setOutboundBillType(9);
        row.setOutboundBillId(source.getLong("billId"));
        row.setOutboundBillLineId(source.getLong("productLineId"));
        row.setOutboundSkuLineId(source.getLong("skuLineId"));
        row.setPdId(source.getLong("pdId"));
        row.setSkuPdId(source.getLong("skuPdId"));
        row.setTenantId(source.getLong("tenantId"));
        row.setOrgId(source.getLong("orgId"));
        row.setQuantityType(type);
        row.setQuantity(source.getBigDecimal(type == 0 ? "normalQuantity" : "giveawayQuantity"));
        row.setOriginalAdjustmentId(0L);
        row.setReturnBillType(0);
        row.setReturnBillId(0L);
        row.setReturnBillLineId(0L);
        row.setDeleteFlag(0);
        row.setVersion(0L);
        return row;
    }

    private JSONObject evidence(JSONObject source) {
        JSONObject evidence = new JSONObject();
        evidence.put("schemaVersion", 1);
        evidence.put("document", source);
        return evidence;
    }

    private void seal(WmsOutboundCostAdjustment row, String key, JSONObject evidence) {
        row.setIdempotencyKey(key);
        row.setAdjustmentNo("OCA-" + digestService.digest(key).substring(0, 56));
        row.setSourceEvidence(digestService.canonicalize(evidence));
        row.setSourceDigest(digestService.digestPayload(row.getSourceEvidence()));
    }

    private boolean same(BigDecimal left, BigDecimal right) {
        return left == null ? right == null : right != null && left.compareTo(right) == 0;
    }

    private void require(boolean condition, String code) {
        if (!condition) {
            throw new IllegalStateException(code);
        }
    }
}
