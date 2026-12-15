package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.migration.dao.MigrationDryRunMapper;
import com.huake.erp.wms.migration.model.MigrationLegacyActionRecord;
import com.huake.erp.wms.migration.model.MigrationOutboundLineCandidate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 历史出库业务产品行批量解析服务。
 *
 * @author kimi0614
 * @since 2026-08-26
 */
@Service
@Slf4j
public class LegacyOutboundLineResolver {

    /**
     * 出库阶段已经注册并可解析的关系单据类型。
     */
    private static final Set<Integer> SUPPORTED_BILL_TYPES = Set.of(9, 15, 20, 109, 114, 117, 137);

    @Resource
    private MigrationDryRunMapper mapper;

    /**
     * 按单据类型、单据、产品和 SKU 唯一解析每条 OBD 对应的 ERP 产品行。
     *
     * @param records OBD 来源投影
     * @return 已填充真实业务产品行的来源投影
     */
    public List<MigrationLegacyActionRecord> resolve(List<MigrationLegacyActionRecord> records) {
        if (records == null || records.isEmpty()) {
            return List.of();
        }
        Map<Long, List<MigrationOutboundLineCandidate>> candidates = candidates(records);
        for (MigrationLegacyActionRecord record : records) {
            List<MigrationOutboundLineCandidate> resolved = resolvedCandidates(
                    record, candidates.get(record.getSourceId()));
            if (resolved.isEmpty()) {
                throw new IllegalStateException("OUTBOUND_BUSINESS_LINE_MISSING:" + record.getSourceId());
            }
            if (resolved.size() != 1) {
                throw new IllegalStateException("OUTBOUND_BUSINESS_LINE_AMBIGUOUS:" + record.getSourceId());
            }
            MigrationOutboundLineCandidate line = resolved.get(0);
            if (!matched(record, line)) {
                throw new IllegalStateException("OUTBOUND_BUSINESS_LINE_MISMATCH:" + record.getSourceId());
            }
            record.setExecutionLineId(line.getLineId());
            record.setExecutionLineKey(line.getLineKey());
            record.setRelationOrderLineId(line.getLineId());
        }
        log.debug("历史出库业务产品行解析完成，recordCount={}", records.size());
        return records;
    }

    /**
     * 统计不能唯一解析真实业务产品行的 OBD 数量。
     *
     * @param records OBD 来源投影
     * @return 不能唯一解析的数量
     */
    public long countInvalid(List<MigrationLegacyActionRecord> records) {
        if (records == null || records.isEmpty()) {
            return 0L;
        }
        Map<Long, List<MigrationOutboundLineCandidate>> candidates = candidates(records);
        return records.stream().filter(record -> {
            List<MigrationOutboundLineCandidate> resolved = resolvedCandidates(
                    record, candidates.get(record.getSourceId()));
            return resolved.size() != 1 || !matched(record, resolved.get(0));
        }).count();
    }

    /**
     * 按失败原因统计出库业务产品行解析问题，供 dry-run 返回可直接修复的证据摘要。
     *
     * @param records OBD 来源投影
     * @return 缺失、多匹配和身份不一致数量
     */
    public Map<String, Long> countInvalidByReason(List<MigrationLegacyActionRecord> records) {
        Map<String, Long> result = new LinkedHashMap<>();
        result.put("OUTBOUND_LINE_MISSING", 0L);
        result.put("OUTBOUND_LINE_AMBIGUOUS", 0L);
        result.put("OUTBOUND_LINE_MISMATCH", 0L);
        if (records == null || records.isEmpty()) {
            return result;
        }
        Map<Long, List<MigrationOutboundLineCandidate>> candidates = candidates(records);
        records.forEach(record -> {
            String reason = invalidReason(record, candidates.get(record.getSourceId()));
            if (reason == null) {
                return;
            }
            result.computeIfPresent(reason, (key, value) -> value + 1);
        });
        return result;
    }

    /**
     * 返回每类出库产品行解析失败的 OBD 主键。
     */
    public Map<String, List<String>> invalidIdsByReason(List<MigrationLegacyActionRecord> records) {
        Map<String, List<String>> result = new LinkedHashMap<>();
        if (records == null || records.isEmpty()) {
            return result;
        }
        Map<Long, List<MigrationOutboundLineCandidate>> candidates = candidates(records);
        records.forEach(record -> {
            String reason = invalidReason(record, candidates.get(record.getSourceId()));
            if (reason != null) {
                result.computeIfAbsent(reason, key -> new ArrayList<>()).add(String.valueOf(record.getSourceId()));
            }
        });
        return result;
    }

    private Map<Long, List<MigrationOutboundLineCandidate>> candidates(
            List<MigrationLegacyActionRecord> records) {
        List<MigrationOutboundLineCandidate> values = new ArrayList<>();
        appendCandidates(values, 9, sourceIds(records, 9));
        appendCandidates(values, 15, sourceIds(records, 15));
        appendCandidates(values, 20, sourceIds(records, 20));
        appendCandidates(values, 109, sourceIds(records, 109));
        appendCandidates(values, 114, sourceIds(records, 114));
        appendCandidates(values, 117, sourceIds(records, 117));
        appendCandidates(values, 137, sourceIds(records, 137));
        return values.stream()
                .collect(Collectors.groupingBy(MigrationOutboundLineCandidate::getSourceId));
    }

    private void appendCandidates(List<MigrationOutboundLineCandidate> values,
                                  Integer billType, List<Long> sourceIds) {
        if (!sourceIds.isEmpty()) {
            values.addAll(mapper.selectOutboundLineCandidates(billType, sourceIds));
        }
    }

    private List<Long> sourceIds(List<MigrationLegacyActionRecord> records, Integer billType) {
        return records.stream()
                .filter(record -> SUPPORTED_BILL_TYPES.contains(record.getRelationOrderType()))
                .filter(record -> Objects.equals(record.getRelationOrderType(), billType))
                .map(MigrationLegacyActionRecord::getSourceId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private List<MigrationOutboundLineCandidate> unique(List<MigrationOutboundLineCandidate> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        return values.stream().collect(Collectors.toMap(MigrationOutboundLineCandidate::getLineId,
                value -> value, (left, right) -> left)).values().stream().toList();
    }

    /**
     * 先按库存产品身份取得候选，只有销售出库出现多条产品行时才使用冻结源单消歧。
     *
     * @param record OBD 来源
     * @param values 同一出库单内按产品和 SKU 身份匹配的候选
     * @return 最终候选；返回多条表示仍存在歧义
     */
    private List<MigrationOutboundLineCandidate> resolvedCandidates(
            MigrationLegacyActionRecord record, List<MigrationOutboundLineCandidate> values) {
        List<MigrationOutboundLineCandidate> identityCandidates = unique(values);
        if (identityCandidates.size() <= 1 || !Integer.valueOf(9).equals(record.getRelationOrderType())) {
            return identityCandidates;
        }
        List<MigrationOutboundLineCandidate> traced = identityCandidates.stream()
                .filter(candidate -> Integer.valueOf(1).equals(candidate.getSourceTraceMatched()))
                .toList();
        return traced.isEmpty() ? identityCandidates : traced;
    }

    private String invalidReason(MigrationLegacyActionRecord record,
                                 List<MigrationOutboundLineCandidate> values) {
        List<MigrationOutboundLineCandidate> identityCandidates = unique(values);
        if (identityCandidates.isEmpty()) {
            return "OUTBOUND_LINE_MISSING";
        }
        List<MigrationOutboundLineCandidate> resolved = resolvedCandidates(record, identityCandidates);
        if (resolved.size() != 1) {
            return "OUTBOUND_LINE_AMBIGUOUS";
        }
        return matched(record, resolved.get(0)) ? null : "OUTBOUND_LINE_MISMATCH";
    }

    private boolean matched(MigrationLegacyActionRecord record, MigrationOutboundLineCandidate line) {
        return Objects.equals(record.getRelationOrderType(), line.getBillType())
                && Objects.equals(record.getPdId(), line.getPdId())
                && Objects.equals(record.getSkuPdId(), line.getSkuPdId())
                && line.getLineId() != null && line.getLineId() > 0
                && line.getLineKey() != null && !line.getLineKey().isBlank();
    }
}
