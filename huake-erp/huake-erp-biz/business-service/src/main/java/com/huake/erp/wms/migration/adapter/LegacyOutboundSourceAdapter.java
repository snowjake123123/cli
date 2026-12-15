package com.huake.erp.wms.migration.adapter;

import com.huake.erp.wms.api.dto.migration.MigrationActionKeyConstants;
import com.huake.erp.wms.api.dto.migration.MigrationBillInfoDto;
import com.huake.erp.wms.api.dto.migration.MigrationBillLineInfoDto;
import com.huake.erp.wms.api.dto.migration.MigrationOutboundSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceIdentityDto;
import com.huake.erp.wms.migration.dao.MigrationDryRunMapper;
import com.huake.erp.wms.migration.enums.MigrationSourceKind;
import com.huake.erp.wms.migration.model.MigrationActionDescriptor;
import com.huake.erp.wms.migration.model.MigrationActionTraceSourceRecord;
import com.huake.erp.wms.migration.model.MigrationDryRunIssue;
import com.huake.erp.wms.migration.model.MigrationLegacyActionRecord;
import com.huake.erp.wms.migration.model.MigrationSourceDryRunResult;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import com.huake.erp.wms.migration.service.LegacyOutboundLineResolver;
import com.huake.erp.wms.migration.service.MigrationActionTraceAssembler;
import com.huake.erp.wms.migration.service.MigrationActionTraceQueryService;
import com.huake.erp.wms.migration.service.MigrationDigestService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 旧出库来源适配器。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Component
public class LegacyOutboundSourceAdapter implements MigrationSourceStageAdapter {

    private static final int DRY_RUN_PAGE_SIZE = 500;
    private static final int PROGRESS_PAGE_INTERVAL = 10;

    @Resource
    private MigrationDryRunMapper mapper;
    @Resource
    private MigrationDigestService digestService;
    @Resource
    private LegacyOutboundLineResolver outboundLineResolver;
    @Resource
    private MigrationActionTraceQueryService actionTraceQueryService;
    @Resource
    private MigrationActionTraceAssembler actionTraceAssembler;

    /**
     * 按出库主键读取来源。
     */
    public List<MigrationOutboundSourceDto> scan(MigrationSourceScanContext context, Long lastId, Integer limit) {
        long startedAt = System.currentTimeMillis();
        List<Long> sourceIds = mapper.selectLegacyOutboundPageKeys(context.sourceCutoffAt(), lastId, limit);
        if (sourceIds.isEmpty()) {
            return List.of();
        }
        log.info("历史出库来源分页键查询完成，lastId={}，limit={}，keyCount={}，耗时={}ms",
                lastId, limit, sourceIds.size(), System.currentTimeMillis() - startedAt);
        List<MigrationLegacyActionRecord> records = mapper.selectLegacyOutbounds(
                context.sourceCutoffAt(), sourceIds);
        log.info("历史出库来源详情查询完成，firstId={}，lastId={}，recordCount={}，耗时={}ms",
                sourceIds.get(0), sourceIds.get(sourceIds.size() - 1), records.size(),
                System.currentTimeMillis() - startedAt);
        List<MigrationLegacyActionRecord> resolved = outboundLineResolver.resolve(records);
        Map<Long, List<MigrationActionTraceSourceRecord>> traces = actionTraceQueryService.outbound(sourceIds);
        return resolved
                .stream().flatMap(record -> {
                    if (record.getBindingCandidateCount() == null || record.getBindingCandidateCount() != 1L) {
                        throw new IllegalStateException("OUTBOUND_BINDING_NOT_UNIQUE:" + record.getSourceId());
                    }
                    List<MigrationOutboundSourceDto> values = new ArrayList<>();
                    List<MigrationActionTraceSourceRecord> candidates = traces.getOrDefault(
                            record.getSourceId(), List.of());
                    MigrationOutboundSourceDto forward = toDto(record, candidates,
                            List.of(new MigrationActionDescriptor(9, MigrationActionKeyConstants.OUTBOUND)));
                    values.add(forward);
                    if (record.getRushBackTime() != null || Integer.valueOf(2).equals(record.getRecordStatus())) {
                        values.add(toReversalDto(record, forward, candidates));
                    }
                    return values.stream();
                }).toList();
    }

    @Override
    public MigrationSourceKind sourceKind() {
        return MigrationSourceKind.LEGACY_OUTBOUND;
    }

    @Override
    public Set<Integer> supportedBillTypes() {
        return Set.of(9, 15, 20, 109, 114, 117, 137);
    }

    @Override
    public MigrationSourceDryRunResult dryRun(MigrationSourceScanContext context) {
        long count = mapper.countLegacyOutbounds(context.sourceCutoffAt());
        MigrationSourceDryRunResult result = new MigrationSourceDryRunResult();
        result.getCandidateCounts().put("LEGACY_OUTBOUND", count);
        if (count == 0) {
            result.getIssues().add(new MigrationDryRunIssue("LEGACY_OUTBOUND_EMPTY", "LEGACY_OUTBOUND", 1, 0L,
                    "确认出库记录范围；空阶段必须显式发送零记录尾片"));
        }
        long invalid = appendInvalidLineReasons(context, result);
        if (invalid > 0) {
            result.getIssues().add(new MigrationDryRunIssue("OUTBOUND_BUSINESS_LINE_UNRESOLVED",
                    "LEGACY_OUTBOUND", 2, invalid,
                    "按冻结记录源单定位真实ERP产品行；售后普通出库追溯拣配单after_sales_order_id，售后直发追溯出运计划source_order_id；禁止使用obd_id或relation_id兜底"));
        }
        return result;
    }

    /**
     * 统计出库业务产品行解析失败原因并写入候选摘要。
     */
    private long appendInvalidLineReasons(MigrationSourceScanContext context,
                                          MigrationSourceDryRunResult result) {
        long startedAt = System.currentTimeMillis();
        log.info("历史出库业务行dry-run开始，cutoffAt={}，pageSize={}",
                context.sourceCutoffAt(), DRY_RUN_PAGE_SIZE);
        Long lastId = 0L;
        long invalid = 0L;
        long scanned = 0L;
        int page = 0;
        while (true) {
            List<MigrationLegacyActionRecord> records = mapper.selectLegacyOutboundLineChecks(
                    context.sourceCutoffAt(), lastId, DRY_RUN_PAGE_SIZE);
            if (records.isEmpty()) {
                log.info("历史出库业务行dry-run完成，pageCount={}，scannedCount={}，invalidCount={}，耗时={}ms",
                        page, scanned, invalid, System.currentTimeMillis() - startedAt);
                return invalid;
            }
            page++;
            scanned += records.size();
            Map<String, List<String>> reasons = outboundLineResolver.invalidIdsByReason(
                    records);
            reasons.forEach((reason, ids) -> {
                result.getCandidateCounts().merge(reason, (long) ids.size(), Long::sum);
                ids.forEach(id -> result.addIssueRecordId("OUTBOUND_BUSINESS_LINE_UNRESOLVED", id));
            });
            invalid += reasons.values().stream().mapToLong(List::size).sum();
            long cursor = records.get(records.size() - 1).getSourceId();
            if (cursor <= lastId) {
                throw new IllegalStateException("LEGACY_SOURCE_CURSOR_NOT_ADVANCED:LEGACY_OUTBOUND");
            }
            lastId = cursor;
            if (page % PROGRESS_PAGE_INTERVAL == 0) {
                log.info("历史出库业务行dry-run进度，page={}，scannedCount={}，invalidCount={}，lastObdId={}",
                        page, scanned, invalid, lastId);
            }
            if (records.size() < DRY_RUN_PAGE_SIZE) {
                log.info("历史出库业务行dry-run完成，pageCount={}，scannedCount={}，invalidCount={}，耗时={}ms",
                        page, scanned, invalid, System.currentTimeMillis() - startedAt);
                return invalid;
            }
        }
    }

    private MigrationOutboundSourceDto toDto(MigrationLegacyActionRecord record,
                                             List<MigrationActionTraceSourceRecord> candidates,
                                             List<MigrationActionDescriptor> actions) {
        MigrationOutboundSourceDto source = new MigrationOutboundSourceDto();
        source.setTenantId(record.getTenantId());
        source.setOrgId(record.getOrgId());
        source.setSourceTable("wms_inv_obd_record");
        source.setSourcePrimaryKey(String.valueOf(record.getSourceId()));
        source.setSourceEffectiveAt(record.getEffectiveAt());
        source.setOutboundIdentity(LegacyBalanceSourceAdapter.identity("wms_inv_obd_record", record.getSourceId(), record.getEffectiveAt()));
        source.setInventoryIdentity(LegacyBalanceSourceAdapter.balanceIdentity(record.getInvId(),
                record.getSystemBatchId(), record.getEffectiveAt()));
        source.setInboundIdentity(LegacyBalanceSourceAdapter.identity("wms_inv_ibd_record", record.getIbdId(), record.getEffectiveAt()));
        source.setFreezeIdentity(LegacyBalanceSourceAdapter.identity("wms_inv_frz_record", record.getFrzId(), record.getEffectiveAt()));
        MigrationBillInfoDto relationBill = new MigrationBillInfoDto();
        relationBill.setOrderType(record.getRelationOrderType());
        relationBill.setOrderId(record.getRelationOrderId());
        relationBill.setOrderCode(record.getRelationOrderCode());
        relationBill.setCreatorId(record.getRelationOrderCreatorId());
        source.setRelationBill(relationBill);
        MigrationBillLineInfoDto executionLine = new MigrationBillLineInfoDto();
        executionLine.setLineId(record.getExecutionLineId());
        executionLine.setLineKey(record.getExecutionLineKey());
        executionLine.setPdId(record.getPdId());
        executionLine.setSkuPdId(record.getSkuPdId());
        executionLine.setQuantity(record.getQuantity());
        executionLine.setWarehouseId(record.getWarehouseId());
        executionLine.setPositionId(record.getPositionId());
        source.setExecutionLine(executionLine);
        source.setBindIdentity(record.getBindId() == null ? null
                : LegacyBalanceSourceAdapter.identity("wms_inv_bd_record", record.getBindId(), record.getEffectiveAt()));
        source.setInventoryBalanceDetailId(record.getInvId());
        source.setInboundReceiptDetailId(record.getInboundReceiptDetailId());
        source.setSystemBatchId(record.getSystemBatchId());
        source.setWarehouseType(record.getWarehouseType());
        source.setQuantity(record.getQuantity());
        source.setUnitPrice(record.getUnitPrice());
        source.setAmount(record.getAmount());
        source.setSourceCostAmount(record.getAmount());
        source.setDocumentCostAmount(record.getDocumentCostAmount());
        source.setSourceModifiedBy(record.getCostModifiedBy());
        source.setSourceModifiedAt(record.getCostModifiedAt());
        source.setCostEvidence("PENDING_COST_REPLAY");
        // 原出库记录恒为正向出库语义：已冲回/冲销场景由 toReversalDto 的独立逆向来源片承载冲销动作。
        // 若正向记录也被标 REVERSED，回放侧会把它当冲销处理，原出库扣减丢失、库存虚增（TX-025 第二层）。
        source.setOutboundDisposition("HISTORICAL_FACT");
        // 旧字段仅保留来源审计；V2 动作轨迹中的三层单据和行由组装器执行严格完整性校验。
        source.setOriginSourceBillType(record.getOriginSourceBillType());
        source.setOriginSourceBillId(record.getOriginSourceBillId());
        source.setOriginSourceBillCode(record.getOriginSourceBillCode());
        source.setOriginSourceBillCreatorId(record.getOriginSourceBillCreatorId());
        source.setActionTraces(actionTraceAssembler.assembleActions(
                sourceKind().name(), record.getSourceId(), candidates, actions));
        source.setSceneCode(candidates.get(0).getSceneCode());
        source.setRecordDigest(digestService.digest(source));
        return source;
    }

    /**
     * 将已冲回 OBD 拆成独立逆向来源片，保留原出库事实。
     */
    private MigrationOutboundSourceDto toReversalDto(MigrationLegacyActionRecord record,
                                                     MigrationOutboundSourceDto forward,
                                                     List<MigrationActionTraceSourceRecord> candidates) {
        MigrationOutboundSourceDto reversal = toDto(record, candidates,
                List.of(new MigrationActionDescriptor(10, MigrationActionKeyConstants.REVERSE_OUTBOUND)));
        reversal.setSourcePrimaryKey(record.getSourceId() + ":REVERSE_OUTBOUND");
        reversal.setSourceSubKey("REVERSE_OUTBOUND");
        reversal.setSourceEffectiveAt(record.getRushBackTime() == null
                ? record.getEffectiveAt() : record.getRushBackTime());
        reversal.setReversalIdentity(forward.getOutboundIdentity());
        MigrationSourceIdentityDto own = new MigrationSourceIdentityDto();
        own.setSourceTable("wms_inv_obd_record");
        own.setSourcePrimaryKey(reversal.getSourcePrimaryKey());
        own.setSourceEffectiveAt(reversal.getSourceEffectiveAt());
        reversal.setOutboundIdentity(own);
        reversal.setOutboundDisposition("REVERSED");
        reversal.setRecordDigest(digestService.digest(reversal));
        return reversal;
    }
}
