package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.wms.migration.model.MigrationCostRepairPlan;
import com.huake.erp.wms.service.inv.WmsOutboundCostAdjustmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 成本补修页的完整业务展示成本来源与独立历史审计，不能用展示价差替代库存计价证明。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MigrationDisplayCostAuditService {
    private final WmsOutboundCostAdjustmentService auditService;
    private final MigrationDigestService digestService;

    /**
     * 全页一次定位原单；各账组保存关联完整单据及全部有效旧出库，不截取当前SKU。
     *
     * @param snapshots 当前页完整成本组
     */
    public void attachSources(List<JSONObject> snapshots) {
        JSONObject sources = auditService.readHistoricalSourcesByOutbounds(outboundIds(snapshots));
        for (JSONObject snapshot : snapshots) {
            snapshot.put("displayCostAuditSources", project(sources, outboundIds(List.of(snapshot))));
        }
    }

    /**
     * 审计来源缺失或歧义保留独立诊断；金额和币种的未知元数据不制造金融阻塞。
     *
     * @param snapshot 具有完整单据来源的账组
     * @param plan 已按库存在线算法生成的计划
     */
    public void assess(JSONObject snapshot, MigrationCostRepairPlan plan) {
        JSONObject audit = auditService.planHistorical(snapshot.getJSONObject("displayCostAuditSources"));
        List<JSONObject> issues = audit.getList("issues", JSONObject.class);
        if (issues.isEmpty()) {
            return;
        }
        log.debug("历史展示审计来源未通过，target={}，issues={}", plan.getResult().getTargetId(), issues.size());
        for (JSONObject issue : issues) {
            plan.issue(issue.getString("code"), issue.getOrDefault("outboundId", issue.get("billId")),
                    "displayCostAuditSources", null, issue, "核对完整销售出库单与有效OBD，不以展示额覆盖库存成本");
        }
        // 审计缺证的组不先提交金融半结果；同页其它完整单的基线仍可独立补齐。
        List.of(plan.getSettlementUpdates(), plan.getLayerUpdates(), plan.getLayerInserts(), plan.getPoolUpdates(),
                plan.getPoolInserts(), plan.getEvidenceUpdates(), plan.getLayerSourceUpdates(),
                plan.getTransitIdentityUpdates()).forEach(List::clear);
        plan.getResult().setStatus(3);
        plan.getResult().setReasonCode("REPAIR_DISPLAY_COST_AUDIT_SOURCE_UNPROVEN");
        plan.attachIssues();
    }

    /**
     * 执行页集中补写历史观测基线，独立事务结果不表示外层金融页已经修复。
     *
     * @param snapshots 已绑定预检且写前复读通过的完整页
     */
    public void appendHistorical(List<JSONObject> snapshots) {
        if (snapshots.isEmpty()) {
            return;
        }
        log.debug("开始核对成本页历史展示审计，groups={}", snapshots.size());
        // 1. 重新读取有界页内完整单，逐组比较原文，禁止跨组拼出未经预检的新证据。
        JSONObject current = auditService.readHistoricalSourcesByOutbounds(outboundIds(snapshots));
        for (JSONObject snapshot : snapshots) {
            JSONObject expected = snapshot.getJSONObject("displayCostAuditSources");
            JSONObject actual = project(current, outboundIds(List.of(snapshot)));
            if (!Objects.equals(digestService.digest(expected), digestService.digest(actual))) {
                throw new IllegalStateException("REPAIR_PRECHECK_CHANGED");
            }
        }
        // 2. 同单跨SKU、跨仓别只追加一次；稳定业务键处理跨页重试和重复引用。
        JSONObject result = auditService.appendHistorical(current, digestService.digest(current));
        log.info("成本页历史展示审计完成，groups={}，written={}，existing={}，issues={}", snapshots.size(),
                result.get("writtenCount"), result.get("existingCount"), result.getJSONArray("issues").size());
    }

    private List<Long> outboundIds(List<JSONObject> snapshots) {
        return snapshots.stream().flatMap(snapshot -> snapshot.getJSONArray("outbounds").toList(JSONObject.class).stream())
                .filter(row -> "wms_inv_obd_record".equals(row.getString("sourceTable")))
                .map(row -> row.getLong("sourcePrimaryKey")).filter(id -> id != null && id > 0).distinct().sorted().toList();
    }

    /**
     * 保留关联原序和重复行，完整单投影不能掩盖关系或同SKU多业务行歧义。
     */
    private JSONObject project(JSONObject sources, Collection<Long> outboundIds) {
        List<JSONObject> links = sources.getJSONArray("outboundBillLinks").toList(JSONObject.class).stream()
                .filter(row -> outboundIds.contains(row.getLong("obdId"))).toList();
        Set<Long> bills = links.stream().filter(row -> Objects.equals(row.getInteger("billType"), 9))
                .map(row -> row.getLong("billId")).filter(Objects::nonNull).collect(Collectors.toSet());
        JSONObject result = new JSONObject();
        result.put("requestedOutboundIds", outboundIds);
        result.put("outboundBillLinks", links);
        result.put("billIds", bills.stream().sorted().toList());
        for (String field : List.of("documents", "outbounds")) {
            result.put(field, sources.getJSONArray(field).toList(JSONObject.class).stream()
                    .filter(row -> bills.contains(row.getLong("billId"))).toList());
        }
        return result;
    }
}
