package com.huake.erp.wms.migration.adapter;

import com.huake.erp.wms.api.dto.migration.MigrationBatchInitializationSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationQuantityEvidenceDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceIdentityDto;
import com.huake.erp.wms.migration.dao.MigrationDryRunMapper;
import com.huake.erp.wms.migration.enums.MigrationSourceKind;
import com.huake.erp.wms.migration.model.MigrationBatchInitializationSourceRecord;
import com.huake.erp.wms.migration.model.MigrationDryRunIssue;
import com.huake.erp.wms.migration.model.MigrationSourceDryRunResult;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import com.huake.erp.wms.migration.service.MigrationDigestService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;

/**
 * ERP 历史系统批次初始化来源适配器。
 *
 * <p>发送的 {@code systemBatchId} 仅是 ERP 来源键；WMS 检查点 5 会生成自己的系统批次主键，
 * 后续检查点通过对象映射反查目标 ID。</p>
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Component
public class LegacyBatchInitializationSourceAdapter implements MigrationSourceStageAdapter {

    @Resource
    private MigrationDryRunMapper mapper;
    @Resource
    private MigrationDigestService digestService;

    /**
     * 按 ERP 历史批次主键读取来源。
     */
    public List<MigrationBatchInitializationSourceDto> scan(MigrationSourceScanContext context,
                                                            String initializationNo, Long lastId, Integer limit) {
        return mapper.selectLegacyBatchInitializationSources(initializationNo, lastId, limit).stream().map(this::toDto).toList();
    }

    @Override
    public MigrationSourceKind sourceKind() {
        return MigrationSourceKind.BATCH_INITIALIZATION;
    }

    @Override
    public Set<Integer> supportedBillTypes() {
        return Set.of();
    }

    /**
     * 执行不依赖具体迁移批次的预演。
     *
     * <p>批次初始化来源必须由已准备批次的 {@code initializationNo} 精确限定；通用 dry-run
     * 尚未创建迁移批次，因此不读取或汇总全部初始化号，避免把其他迁移任务混入本批次。</p>
     *
     * @param context 来源扫描上下文
     * @return 空预演结果，具体初始化号在来源分片准备前校验
     */
    @Override
    public MigrationSourceDryRunResult dryRun(MigrationSourceScanContext context) {
        return new MigrationSourceDryRunResult();
    }

    /**
     * 执行批次初始化来源的只读预演。
     */
    public MigrationSourceDryRunResult dryRun(MigrationSourceScanContext context, String initializationNo) {
        MigrationSourceDryRunResult result = new MigrationSourceDryRunResult();
        long blocked = mapper.countLegacyBatchInitializationMismatch(initializationNo);
        result.getCandidateCounts().put("BATCH_INITIALIZATION_BLOCKED", blocked);
        if (blocked > 0) {
            result.getIssues().add(new MigrationDryRunIssue("BATCH_INITIALIZATION_SOURCE_NOT_UNIQUE",
                    "BATCH_INITIALIZATION", 2, blocked, "为每个历史系统批次补齐唯一旧 IBD 来源"));
        }
        return result;
    }

    private MigrationBatchInitializationSourceDto toDto(MigrationBatchInitializationSourceRecord record) {
        MigrationBatchInitializationSourceDto source = new MigrationBatchInitializationSourceDto();
        source.setTenantId(record.getTenantId());
        source.setOrgId(record.getOrgId());
        source.setSourceTable(record.getSourceTable());
        source.setSourcePrimaryKey(String.valueOf(record.getSourcePrimaryKey()));
        source.setSourceSubKey(record.getSourceSubKey());
        source.setSourceEffectiveAt(record.getSourceEffectiveAt());
        source.setSystemBatchId(record.getSystemBatchId());
        source.setSystemBatchNo(record.getSystemBatchNo());
        source.setSystemBatchType(record.getSystemBatchType());
        source.setPdId(record.getPdId());
        source.setSkuPdId(record.getSkuPdId());
        source.setInboundBillType(record.getInboundBillType());
        source.setInboundBillId(record.getInboundBillId());
        source.setInboundBillLineId(record.getInboundBillLineId());
        source.setInboundBillCode(record.getInboundBillCode());
        source.setInboundBillCreatorId(record.getInboundBillCreatorId());
        source.setInboundBusinessDate(record.getInboundBusinessDate());
        source.setDateSource(record.getDateSource());
        source.setFifoReceivedAt(record.getFifoReceivedAt());
        source.setExternalBatchNo(record.getExternalBatchNo());
        MigrationSourceIdentityDto inbound = new MigrationSourceIdentityDto();
        inbound.setSourceTable("wms_inv_ibd_record");
        inbound.setSourcePrimaryKey(String.valueOf(record.getInboundIbdId()));
        inbound.setSourceEffectiveAt(record.getSourceEffectiveAt());
        source.setInboundIdentity(inbound);
        MigrationQuantityEvidenceDto evidence = new MigrationQuantityEvidenceDto();
        evidence.setInventoryQuantity(record.getSourceQuantity());
        evidence.setReconciliationResult("LEGACY_BATCH_INITIALIZATION_SOURCE");
        evidence.setEvidenceDigest(digestService.digest(evidence));
        source.setOwnershipEvidence(evidence);
        source.setRecordDigest(record.getRecordDigest() == null
                ? digestService.digest(source) : record.getRecordDigest());
        source.setBackfillEvidence(record.getBackfillEvidence());
        source.setBatchDecision(record.getBatchDecision());
        return source;
    }
}

