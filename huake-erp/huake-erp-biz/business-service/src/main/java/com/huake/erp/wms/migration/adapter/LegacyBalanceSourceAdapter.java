package com.huake.erp.wms.migration.adapter;

import com.huake.erp.wms.api.dto.migration.MigrationBalanceSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationOperationGuardEvidenceDto;
import com.huake.erp.wms.api.dto.migration.MigrationQuantityEvidenceDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceIdentityDto;
import com.huake.erp.wms.api.dto.migration.MigrationStocktakeGuardEvidenceDto;
import com.huake.erp.wms.migration.dao.MigrationDryRunMapper;
import com.huake.erp.wms.migration.enums.MigrationSourceKind;
import com.huake.erp.wms.migration.model.MigrationDryRunIssue;
import com.huake.erp.wms.migration.model.MigrationLegacyActionRecord;
import com.huake.erp.wms.migration.model.MigrationSourceDryRunResult;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import com.huake.erp.wms.migration.service.MigrationDigestService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;

/**
 * 旧库存余额来源适配器。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Component
public class LegacyBalanceSourceAdapter implements MigrationSourceStageAdapter {

    @Resource
    private MigrationDryRunMapper mapper;
    @Resource
    private MigrationDigestService digestService;

    static MigrationSourceIdentityDto identity(String table, Long id, java.time.LocalDateTime at) {
        MigrationSourceIdentityDto identity = new MigrationSourceIdentityDto();
        identity.setSourceTable(table);
        identity.setSourcePrimaryKey(String.valueOf(id));
        identity.setSourceEffectiveAt(at);
        return identity;
    }

    /**
     * 构造按旧库存和系统批次拆分的余额身份。
     */
    static MigrationSourceIdentityDto balanceIdentity(Long inventoryId, Long systemBatchId,
                                                      java.time.LocalDateTime at) {
        MigrationSourceIdentityDto identity = identity("wms_inv_base", inventoryId, at);
        identity.setSourceSubKey(systemBatchId == null ? null : "BATCH:" + systemBatchId);
        return identity;
    }

    /**
     * 按余额主键游标读取来源。
     */
    public List<MigrationBalanceSourceDto> scan(MigrationSourceScanContext context, Long lastId, Integer limit) {
        return mapper.selectLegacyBalances(lastId, limit)
                .stream().map(this::toDto).toList();
    }

    /**
     * 读取迁移切点时仍有效的操作保护证据。
     */
    public List<MigrationOperationGuardEvidenceDto> scanOperationGuards(MigrationSourceScanContext context) {
        return mapper.selectOperationGuards().stream().map(record -> {
            MigrationOperationGuardEvidenceDto evidence = new MigrationOperationGuardEvidenceDto();
            evidence.setInventoryId(record.getInvId());
            evidence.setLockCount(record.getLockCount());
            evidence.setLockedInboundId(record.getLockedInboundId());
            evidence.setLockedRelationId(record.getLockedRelationId());
            evidence.setSourceOrderType(record.getRelationOrderType());
            evidence.setSourceOrderId(record.getRelationOrderId());
            evidence.setBusinessLineId(record.getLockedInboundId());
            evidence.setCandidateInboundOrderId(record.getRelationOrderId());
            evidence.setCandidateInboundLineId(record.getLockedInboundId());
            evidence.setGuardedQuantity(record.getLockCount());
            evidence.setLockedQuantity(record.getLockCount());
            evidence.setReconciliationResult(record.getLockedInboundId() == null
                    ? "BLOCKED_INBOUND_NOT_UNIQUE" : "CLOSED");
            if (record.getLockedInboundId() == null) {
                evidence.setBlockingReason("锁定数量无法唯一映射到有效入库实收");
            }
            return evidence;
        }).toList();
    }

    /**
     * 读取当前活动盘点锁，开始时间使用旧锁定时间。
     */
    public List<MigrationStocktakeGuardEvidenceDto> scanStocktakeGuards(MigrationSourceScanContext context) {
        return mapper.selectStocktakeGuards().stream().map(record -> {
            MigrationStocktakeGuardEvidenceDto evidence = new MigrationStocktakeGuardEvidenceDto();
            evidence.setLockId(record.getGuardId());
            evidence.setWarehouseId(record.getWarehouseId());
            evidence.setCheckId(record.getCheckId());
            evidence.setCheckCode(record.getCheckCode());
            evidence.setCheckCreatorId(record.getCheckCreatorId());
            evidence.setTenantId(record.getTenantId());
            evidence.setOrgId(record.getOrgId());
            evidence.setLocked(Boolean.TRUE);
            evidence.setFinished(Boolean.FALSE);
            evidence.setStartedAt(record.getGuardCreatedAt());
            evidence.setLegacyCreateTimeMillis(record.getGuardCreatedAt() == null ? null
                    : record.getGuardCreatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
            evidence.setActiveGuardKey("STOCKTAKE:" + record.getOrgId() + ":"
                    + record.getWarehouseId() + ":" + record.getCheckId());
            evidence.setGuardDisposition(record.getCheckId() == null ? "BLOCKED_ORPHAN_LOCK" : "ACTIVE");
            evidence.setBlockingReason(record.getCheckId() == null ? "盘点锁无法映射活动盘点单" : null);
            return evidence;
        }).toList();
    }

    @Override
    public MigrationSourceKind sourceKind() {
        return MigrationSourceKind.LEGACY_BALANCE;
    }

    @Override
    public Set<Integer> supportedBillTypes() {
        return Set.of();
    }

    @Override
    public MigrationSourceDryRunResult dryRun(MigrationSourceScanContext context) {
        long count = mapper.countLegacyBalances();
        MigrationSourceDryRunResult result = new MigrationSourceDryRunResult();
        result.getCandidateCounts().put("LEGACY_BALANCE", count);
        if (count == 0) {
            result.getIssues().add(new MigrationDryRunIssue("LEGACY_BALANCE_EMPTY", "LEGACY_BALANCE", 1, 0L,
                    "确认旧库组织范围是否正确，余额为空时仍需发送零记录阶段尾片"));
        }
        return result;
    }

    private MigrationBalanceSourceDto toDto(MigrationLegacyActionRecord record) {
        MigrationBalanceSourceDto source = new MigrationBalanceSourceDto();
        source.setTenantId(record.getTenantId());
        source.setOrgId(record.getOrgId());
        source.setSourceTable("wms_inv_base");
        // 分页游标必须与 selectLegacyBalances 的 MAX(ibd_id) 保持同一维度；复合键仅用于摘要和幂等身份。
        source.setSourcePrimaryKey(String.valueOf(record.getSourceId()));
        source.setSourceEffectiveAt(record.getEffectiveAt());
        MigrationSourceIdentityDto identity = balanceIdentity(record.getInvId(), record.getSystemBatchId(),
                record.getEffectiveAt());
        source.setInventoryIdentity(identity);
        MigrationQuantityEvidenceDto evidence = new MigrationQuantityEvidenceDto();
        evidence.setInventoryQuantity(record.getQuantity());
        // 可用量不从旧库存总 avl_count 或旧批次冗余字段推导，改由 WMS 回放后的目标分配、拣货和保护事实重算。
        // 旧库存行 lock_count 只作为来源证据保留，不能代替目标余额锁定事实。
        evidence.setAvailableQuantity(record.getAvailableQuantity());
        evidence.setReservedQuantity(record.getQuantity() == null || record.getAvailableQuantity() == null
                ? null : record.getQuantity().subtract(record.getAvailableQuantity()));
        evidence.setLockQuantity(record.getLockCount());
        evidence.setReconciliationResult("PENDING_ACTION_REPLAY");
        source.setQuantityEvidence(evidence);
        source.setNetQuantity(record.getQuantity());
        // 净存量与剩余库存合计互核：两者口径一致（已扣出库），不一致说明旧库快照异常，保留差异供对账甄别。
        source.setInventoryQuantityV2(record.getInventoryQuantityV2());
        source.setBalanceSource("LEGACY_BALANCE_SNAPSHOT");
        source.setPdId(record.getPdId());
        source.setSkuPdId(record.getSkuPdId());
        source.setWarehouseId(record.getWarehouseId());
        source.setPositionId(record.getPositionId());
        source.setSystemBatchId(record.getSystemBatchId());
        source.setExternalBatchId(0L);
        source.setWarehouseType(record.getWarehouseType());
        if (record.getLockCount() != null && record.getLockCount().signum() > 0) {
            MigrationOperationGuardEvidenceDto guard = new MigrationOperationGuardEvidenceDto();
            guard.setInventoryId(record.getInvId());
            guard.setLockCount(record.getLockCount());
            guard.setLockedInboundId(record.getLockedInboundId());
            guard.setLockedRelationId(record.getLockedRelationId());
            guard.setSourceOrderType(record.getRelationOrderType());
            guard.setSourceOrderId(record.getRelationOrderId());
            guard.setBusinessLineId(record.getLockedInboundId());
            guard.setCandidateInboundOrderId(record.getRelationOrderId());
            guard.setCandidateInboundLineId(record.getLockedInboundId());
            guard.setGuardedQuantity(record.getLockCount());
            guard.setLockedQuantity(record.getLockCount());
            guard.setReconciliationResult(record.getLockedInboundId() == null ? "BLOCKED" : "CLOSED");
            source.setOperationGuardEvidence(guard);
        }
        source.setRecordDigest(digestService.digest(source));
        return source;
    }

}
