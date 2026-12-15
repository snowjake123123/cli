package com.huake.erp.wms.service.inv;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.dao.WmsOutboundCostAdjustmentMapper;
import com.huake.erp.wms.entity.WmsOutboundCostAdjustment;
import com.huake.erp.wms.migration.service.MigrationDigestService;
import com.huake.erp.wms.vo.req.WmsOutboundSkuUnitPriceVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.HashSet;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 出库展示成本真实改价与历史差异基线审计，不改库存结转、成本层和成本池。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WmsOutboundCostAdjustmentService
        extends ServiceImpl<WmsOutboundCostAdjustmentMapper, WmsOutboundCostAdjustment> {

    private final OutboundCostAuditPlanner planner;
    private final MigrationDigestService digestService;

    /**
     * 原子更新真实业务展示价格并追加前后审计，同值重试零写。
     *
     * @param request 原有改价接口请求
     */
    @Transactional(rollbackFor = Exception.class)
    public void updatePrices(WmsOutboundSkuUnitPriceVo request) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        requireUser(simpleUser);
        log.info("开始更新出库展示成本，billId={}，skuLineId={}", request.getBillId(),
                request.getOutboundDeliveryProductSkuId());
        // 1. 在事务内读取单、产品、SKU 关系和原价，不能使用请求金额冒充前价。
        if (!JHLongUtil.isNotNullOrZero(request.getBillId())
                || !JHLongUtil.isNotNullOrZero(request.getOutboundDeliveryProductSkuId())) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_SKU_NOT_EXIST);
        }
        List<Map<String, Object>> documents = baseMapper.selectDocumentSources(List.of(request.getBillId()));
        JSONObject before = documents.stream().map(JSONObject::new)
                .filter(row -> Objects.equals(row.getLong("skuLineId"), request.getOutboundDeliveryProductSkuId()))
                .findFirst().orElseThrow(() -> new ServiceException(WmsErrorCode.OUTBOUND_SKU_NOT_EXIST));
        verifyScope(before, simpleUser);
        if (request.getOutboundDeliveryProductId() != null
                && !Objects.equals(request.getOutboundDeliveryProductId(), before.getLong("productLineId"))) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_SKU_NOT_EXIST);
        }
        if (!Objects.equals(before.getInteger("billStatus"), 3)) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_UNIT_PRICE_NOT_EDIT);
        }
        if (request.getSupplyInfos() != null && !request.getSupplyInfos().isEmpty()) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_GIVEAWAY_COUNT_UPSTREAM_ONLY);
        }
        JSONObject after = new JSONObject(before);
        applyRequestedPrice(after, "reportUnitCost", "reportAmount", request.getOutboundUnitPrice(), request.getOutboundCost());
        applyRequestedPrice(after, "giveawayUnitCost", "giveawayAmount", request.getGiveawayUnitPrice(), request.getGiveawayOutboundCost());
        List<WmsOutboundCostAdjustment> records;
        try {
            records = planner.manual(before, after, simpleUser.getUserId(), LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS));
        } catch (IllegalStateException exception) {
            log.warn("出库展示成本来源不完整，billId={}，skuLineId={}，code={}", request.getBillId(),
                    request.getOutboundDeliveryProductSkuId(), exception.getMessage());
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        if (records.isEmpty()) {
            log.info("出库展示成本同值重试，billId={}，skuLineId={}", request.getBillId(), request.getOutboundDeliveryProductSkuId());
            return;
        }
        // 2. 版本及全部价格、数量 CAS 防止并发覆盖；审计失败会回滚本次业务字段。
        if (baseMapper.updateDisplayCost(before, after) != 1) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_CONCURRENT_CHANGED);
        }
        persistRecords(records, simpleUser);
        verifyStored(records);
        log.info("出库展示成本及审计已保存，billId={}，skuLineId={}，auditCount={}", request.getBillId(),
                request.getOutboundDeliveryProductSkuId(), records.size());
    }

    /**
     * 供类型 6/2 组快照调用：读取完整单据及旧 OBD，仅做本地取证。
     *
     * @param billIds 当前页涉及的销售出库单
     * @return 有序完整来源，纳入预检和写前复读摘要
     */
    public JSONObject readHistoricalSources(Collection<Long> billIds) {
        List<Long> ids = billIds.stream().filter(JHLongUtil::isNotNullOrZero).distinct().sorted().toList();
        JSONObject sources = new JSONObject();
        sources.put("billIds", ids);
        sources.put("documents", ids.isEmpty() ? List.of() : baseMapper.selectDocumentSources(ids));
        sources.put("outbounds", ids.isEmpty() ? List.of() : baseMapper.selectLegacyOutbounds(ids));
        return sources;
    }

    /**
     * 按成本页的旧 OBD 批量定位单据，再读取完整单据来源；不截断完整账组。
     *
     * @param outboundIds 本页所有旧 OBD 主键
     * @return 完整来源及原始定位关系，缺关系不能静默丢弃
     */
    public JSONObject readHistoricalSourcesByOutbounds(Collection<Long> outboundIds) {
        List<Long> ids = outboundIds.stream().filter(JHLongUtil::isNotNullOrZero).distinct().sorted().toList();
        List<Map<String, Object>> links = ids.isEmpty() ? List.of() : baseMapper.selectBillsByLegacyOutbounds(ids);
        List<Long> billIds = links.stream().map(JSONObject::new)
                .filter(row -> Objects.equals(row.getInteger("billType"), 9))
                .map(row -> row.getLong("billId")).filter(JHLongUtil::isNotNullOrZero).distinct().sorted().toList();
        JSONObject sources = readHistoricalSources(billIds);
        sources.put("requestedOutboundIds", ids);
        sources.put("outboundBillLinks", links);
        return sources;
    }

    /**
     * 生成独立历史基线计划，缺证只写诊断，已有正确库存金额仍保持原值。
     *
     * @param sources readHistoricalSources 返回的完整来源
     * @return records 为审计候选，issues 为仍需保留的来源或金融解释缺口
     */
    public JSONObject planHistorical(JSONObject sources) {
        // 1. 保留完整单据及关系反证，缺失和多义来源不能被匹配部分掩盖。
        List<Map<String, Object>> documents = maps(sources, "documents");
        List<Map<String, Object>> outbounds = maps(sources, "outbounds");
        Map<String, List<Map<String, Object>>> documentGroups = documents.stream()
                .collect(Collectors.groupingBy(this::sourceKey, LinkedHashMap::new, Collectors.toList()));
        Map<String, List<Map<String, Object>>> grouped = outbounds.stream().collect(Collectors.groupingBy(this::sourceKey));
        List<WmsOutboundCostAdjustment> records = new ArrayList<>();
        List<Map<String, Object>> issues = new ArrayList<>();
        List<Map<String, Object>> observations = new ArrayList<>();
        Set<Long> invalidBills = inspectDocumentLinks(sources, documents, issues, observations);
        Map<Long, List<Map<String, Object>>> unidentified = outbounds.stream()
                .filter(row -> !JHLongUtil.isNotNullOrZero(new JSONObject(row).getLong("pdId"))
                        || !JHLongUtil.isNotNullOrZero(new JSONObject(row).getLong("skuPdId")))
                .collect(Collectors.groupingBy(row -> new JSONObject(row).getLong("billId")));
        // 2. 完整单同SKU聚合只做计算；多行和混合赠品不强行拆分，未知展示金额只保留观察。
        for (List<Map<String, Object>> members : documentGroups.values()) {
            Map<String, Object> source = members.get(0);
            try {
                if (invalidBills.contains(new JSONObject(source).getLong("billId"))) {
                    throw new IllegalStateException("REPAIR_DISPLAY_COST_DOCUMENT_RELATION_AMBIGUOUS");
                }
                if (unidentified.containsKey(new JSONObject(source).getLong("billId"))) {
                    throw new IllegalStateException("REPAIR_DISPLAY_COST_IDENTITY_UNPROVEN");
                }
                WmsOutboundCostAdjustment record = planner.historicalGroup(members, grouped.getOrDefault(sourceKey(source), List.of()));
                if (record != null) {
                    records.add(record);
                    // 审计保存本身不证明币种和真实库存差额，不能用它将财务组改为成功。
                    observations.add(issue(source, "REPAIR_DISPLAY_COST_BASELINE_METADATA_UNPROVEN"));
                }
            } catch (IllegalStateException exception) {
                if ("REPAIR_DISPLAY_COST_REPORT_AMOUNT_UNPROVEN".equals(exception.getMessage())) {
                    Map<String, Object> observation = issue(source, exception.getMessage());
                    observation.put("skuLineIds", members.stream().map(row -> row.get("skuLineId")).toList());
                    observation.put("skuPdId", source.get("skuPdId"));
                    observations.add(observation);
                    continue;
                }
                log.warn("历史展示成本基线缺证，billId={}，skuLineId={}，code={}", source.get("billId"),
                        source.get("skuLineId"), exception.getMessage());
                issues.add(issue(source, exception.getMessage()));
            }
        }
        JSONObject plan = new JSONObject();
        plan.put("sourceDigest", digestService.digest(sources));
        plan.put("records", records);
        plan.put("issues", issues);
        plan.put("observations", observations);
        plan.put("financialRepairCompleted", false);
        log.debug("历史展示成本基线计算完成，documents={}，records={}，issues={}",
                documents.size(), records.size(), issues.size());
        return plan;
    }

    private Set<Long> inspectDocumentLinks(JSONObject sources, List<Map<String, Object>> documents,
                                           List<Map<String, Object>> issues, List<Map<String, Object>> observations) {
        Set<Long> invalidBills = new HashSet<>();
        Set<Long> documentIds = documents.stream().map(row -> new JSONObject(row).getLong("billId"))
                .collect(Collectors.toSet());
        Set<Long> deletedBillIds = new HashSet<>();
        if (sources.containsKey("requestedOutboundIds")) {
            Map<Long, List<JSONObject>> links = sources.getJSONArray("outboundBillLinks").toList(JSONObject.class).stream()
                    .collect(Collectors.groupingBy(row -> row.getLong("obdId")));
            for (Long id : sources.getList("requestedOutboundIds", Long.class)) {
                List<JSONObject> matches = links.getOrDefault(id, List.of());
                if (matches.size() != 1) {
                    issues.add(Map.of("code", matches.isEmpty() ? "REPAIR_DISPLAY_COST_DOCUMENT_RELATION_MISSING"
                            : "REPAIR_DISPLAY_COST_DOCUMENT_RELATION_AMBIGUOUS", "outboundId", id));
                    matches.stream().map(row -> row.getLong("billId")).filter(Objects::nonNull).forEach(invalidBills::add);
                    continue;
                }
                JSONObject link = matches.get(0);
                Long billId = link.getLong("billId");
                if (link.getInteger("billType") == null || billId == null) {
                    issues.add(Map.of("code", "REPAIR_DISPLAY_COST_DOCUMENT_RELATION_MISSING", "outboundId", id));
                } else if (!Objects.equals(link.getInteger("billType"), 9)) {
                    observations.add(Map.of("code", "REPAIR_DISPLAY_COST_NON_SALE_SOURCE", "outboundId", id));
                } else if (Objects.equals(link.getInteger("billDeleteFlag"), 1)) {
                    deletedBillIds.add(billId);
                    invalidBills.add(billId);
                    observations.add(Map.of("code", "REPAIR_DISPLAY_COST_DOCUMENT_DELETED", "billId", billId));
                } else if (!Objects.equals(link.getInteger("recordStatus"), 0)) {
                    invalidBills.add(billId);
                    observations.add(Map.of("code", "REPAIR_DISPLAY_COST_OUTBOUND_INACTIVE", "outboundId", id));
                }
            }
        }
        for (Long billId : sources.getList("billIds", Long.class)) {
            if (!documentIds.contains(billId) && !deletedBillIds.contains(billId)) {
                invalidBills.add(billId);
                issues.add(Map.of("code", "REPAIR_DISPLAY_COST_DOCUMENT_OR_SKU_MISSING", "billId", billId));
            }
        }
        return invalidBills;
    }

    /**
     * 在独立本地事务补写历史基线；外层库存页失败后可同键核对，不能重写原基线。
     *
     * @param expectedSources 已纳入预检的来源原文
     * @param expectedDigest 原文规范摘要
     * @return 本次写入数及独立未解问题，不代表库存金融修复成功
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public JSONObject appendHistorical(JSONObject expectedSources, String expectedDigest) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        requireUser(simpleUser);
        log.info("开始补写历史展示成本基线，billCount={}", expectedSources.getJSONArray("billIds").size());
        if (!Objects.equals(expectedDigest, digestService.digest(expectedSources))) {
            throw new IllegalStateException("REPAIR_DISPLAY_COST_EVIDENCE_DIGEST_MISMATCH");
        }
        // 1. 重新读取完整原单，不能从某一成本页切片或旧缓存生成基线。
        JSONObject current = reread(expectedSources);
        if (!Objects.equals(expectedDigest, digestService.digest(current))) {
            throw new IllegalStateException("REPAIR_PRECHECK_CHANGED");
        }
        for (Map<String, Object> source : maps(current, "documents")) {
            verifyScope(new JSONObject(source), simpleUser);
        }
        JSONObject plan = planHistorical(current);
        List<WmsOutboundCostAdjustment> records = plan.getList("records", WmsOutboundCostAdjustment.class);
        if (records.isEmpty()) {
            plan.put("writtenCount", 0);
            return plan;
        }
        // 2. 已存在的稳定业务键必须与原证据一致，删除占位或不同摘要均不能覆盖。
        Map<String, WmsOutboundCostAdjustment> existing = existing(records);
        List<WmsOutboundCostAdjustment> additions = new ArrayList<>();
        for (WmsOutboundCostAdjustment record : records) {
            WmsOutboundCostAdjustment old = existing.get(record.getIdempotencyKey());
            if (old == null) {
                additions.add(record);
            } else {
                verifyRecord(record, old);
            }
        }
        persistRecords(additions, simpleUser);
        verifyStored(records);
        // READ COMMITTED 末次复读可见已提交源变化；提交后的未来变化属于下一真实事件。
        // 基线表示取证时点，不宣称锁住业务来源；旧基线不覆盖，线上真实改价另有 CAS 版本。
        if (!Objects.equals(expectedDigest, digestService.digest(reread(current)))) {
            throw new IllegalStateException("REPAIR_PRECHECK_CHANGED");
        }
        plan.put("writtenCount", additions.size());
        plan.put("existingCount", records.size() - additions.size());
        log.info("历史展示成本基线审计完成，billCount={}，writtenCount={}，existingCount={}",
                current.getJSONArray("billIds").size(), additions.size(), records.size() - additions.size());
        return plan;
    }

    private JSONObject reread(JSONObject sources) {
        return sources.containsKey("requestedOutboundIds")
                ? readHistoricalSourcesByOutbounds(sources.getList("requestedOutboundIds", Long.class))
                : readHistoricalSources(sources.getList("billIds", Long.class));
    }

    private void applyRequestedPrice(JSONObject after, String priceField, String amountField,
                                     BigDecimal price, BigDecimal amount) {
        // 保持原接口语义：只有单价非空才触发该数量属性更新，金额空时保留原值。
        if (price == null) {
            return;
        }
        after.put(priceField, price.setScale(6, RoundingMode.HALF_UP));
        if (amount != null) {
            after.put(amountField, amount.setScale(6, RoundingMode.HALF_UP));
        }
    }

    private void persistRecords(List<WmsOutboundCostAdjustment> records, SimpleUserInfo simpleUser) {
        if (records.isEmpty()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        for (WmsOutboundCostAdjustment record : records) {
            record.setCreateBy(simpleUser.getUserId());
            record.setUpdateBy(simpleUser.getUserId());
            record.setCreateTime(now);
            record.setUpdateTime(now);
        }
        if (!saveBatch(records)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_CONCURRENT_CHANGED);
        }
    }

    private Map<String, WmsOutboundCostAdjustment> existing(List<WmsOutboundCostAdjustment> records) {
        return baseMapper.selectByKeys(records.stream().map(WmsOutboundCostAdjustment::getIdempotencyKey).toList())
                .stream().collect(Collectors.toMap(WmsOutboundCostAdjustment::getIdempotencyKey, Function.identity()));
    }

    private void verifyStored(List<WmsOutboundCostAdjustment> records) {
        Map<String, WmsOutboundCostAdjustment> stored = existing(records);
        for (WmsOutboundCostAdjustment record : records) {
            verifyRecord(record, stored.get(record.getIdempotencyKey()));
        }
    }

    private void verifyRecord(WmsOutboundCostAdjustment expected, WmsOutboundCostAdjustment stored) {
        if (stored == null || !Objects.equals(stored.getDeleteFlag(), 0)
                || !Objects.equals(expected.getTenantId(), stored.getTenantId())
                || !Objects.equals(expected.getOrgId(), stored.getOrgId())
                || !Objects.equals(expected.getAdjustmentType(), stored.getAdjustmentType())
                || !Objects.equals(expected.getSourceDigest(), stored.getSourceDigest())
                || !Objects.equals(stored.getSourceDigest(), digestService.digest(JSON.parse(stored.getSourceEvidence())))
                || !Objects.equals(businessDigest(expected), businessDigest(stored))) {
            throw new IllegalStateException("REPAIR_DISPLAY_COST_AUDIT_CONFLICT");
        }
    }

    private String businessDigest(WmsOutboundCostAdjustment record) {
        JSONObject value = JSONObject.from(record);
        for (String field : List.of("id", "createBy", "updateBy", "createTime", "updateTime", "sourceEvidence")) {
            value.remove(field);
        }
        return digestService.digest(value);
    }

    private void requireUser(SimpleUserInfo simpleUser) {
        if (simpleUser == null || !JHLongUtil.isNotNullOrZero(simpleUser.getUserId())
                || !JHLongUtil.isNotNullOrZero(simpleUser.getTenantId()) || !JHLongUtil.isNotNullOrZero(simpleUser.getOrgId())) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
    }

    private void verifyScope(JSONObject source, SimpleUserInfo simpleUser) {
        if (!Objects.equals(source.getLong("tenantId"), simpleUser.getTenantId())
                || !Objects.equals(source.getLong("orgId"), simpleUser.getOrgId())) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
    }

    private String sourceKey(Map<String, Object> source) {
        JSONObject value = new JSONObject(source);
        return value.getLong("billId") + ":" + value.getLong("pdId") + ":" + value.getLong("skuPdId");
    }

    private Map<String, Object> issue(Map<String, Object> source, String code) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", code);
        result.put("billId", source.get("billId"));
        result.put("skuLineId", source.get("skuLineId"));
        return result;
    }

    private List<Map<String, Object>> maps(JSONObject source, String key) {
        if (source.getJSONArray(key) == null) {
            throw new IllegalStateException("REPAIR_DISPLAY_COST_SOURCE_MISSING");
        }
        return source.getJSONArray(key).toList(JSONObject.class).stream()
                .map(value -> (Map<String, Object>) value).toList();
    }
}
