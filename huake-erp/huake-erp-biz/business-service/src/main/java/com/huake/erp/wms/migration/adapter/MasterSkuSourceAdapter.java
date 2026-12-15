package com.huake.erp.wms.migration.adapter;

import com.huake.erp.wms.api.dto.migration.MigrationSkuInfoDto;
import com.huake.erp.wms.api.dto.migration.MigrationSkuSourceDto;
import com.huake.erp.wms.migration.dao.MigrationMasterDataMapper;
import com.huake.erp.wms.migration.enums.MigrationSourceKind;
import com.huake.erp.wms.migration.model.MigrationDryRunIssue;
import com.huake.erp.wms.migration.model.MigrationMasterDataRepairCandidate;
import com.huake.erp.wms.migration.model.MigrationMasterSkuCursor;
import com.huake.erp.wms.migration.model.MigrationMasterSkuRecord;
import com.huake.erp.wms.migration.model.MigrationSourceDryRunResult;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import com.huake.erp.wms.migration.service.MigrationDigestService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;

/**
 * SKU 主数据历史迁移来源适配器。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Component
public class MasterSkuSourceAdapter implements MigrationSourceStageAdapter {

    private static final String STAGE_CODE = "MASTER_SKU";
    private static final int SEVERITY_BLOCKING = 2;

    @Resource
    private MigrationMasterDataMapper migrationMasterDataMapper;

    @Resource
    private MigrationDigestService migrationDigestService;

    /**
     * 按 SKU 主键游标读取候选快照。
     *
     * @param context     来源扫描上下文
     * @param limit       批量大小
     * @return SKU 来源记录
     */
    public List<MigrationSkuSourceDto> scan(MigrationSourceScanContext context,
                                            String lastCursor, Integer limit) {
        MigrationMasterSkuCursor cursor = MigrationMasterSkuCursor.parse(lastCursor);
        return migrationMasterDataMapper.selectMasterSkuRecords(cursor.tenantId(), cursor.orgId(),
                        cursor.skuPdId(), limit).stream()
                .map(this::toSourceDto)
                .toList();
    }

    /**
     * 对主数据候选做只读闭合检查。
     *
     * @param context 来源扫描上下文
     * @return dry-run结果
     */
    @Override
    public MigrationSourceDryRunResult dryRun(MigrationSourceScanContext context) {
        long candidateCount = migrationMasterDataMapper.countMasterSkuCandidates();
        List<MigrationMasterDataRepairCandidate> repairCandidates =
                migrationMasterDataMapper.selectMasterDataRepairCandidates();
        List<MigrationMasterDataRepairCandidate> pendingRepairCandidates = repairCandidates.stream()
                .filter(MigrationMasterDataRepairCandidate::needsRepair)
                .toList();
        long autoRepairCount = pendingRepairCandidates.stream()
                .filter(MigrationMasterDataRepairCandidate::isAutoRepairable).count();
        long blockingCount = pendingRepairCandidates.stream()
                .filter(candidate -> !candidate.isAutoRepairable()).count();
        MigrationSourceDryRunResult result = new MigrationSourceDryRunResult();
        result.getCandidateCounts().put("MASTER_SKU_CANDIDATES", candidateCount);
        if (autoRepairCount > 0) {
            result.getCandidateCounts().put("MASTER_SKU_AUTO_REPAIR_CANDIDATES", autoRepairCount);
            result.getIssues().add(new MigrationDryRunIssue("MASTER_SKU_AUTO_REPAIR_CANDIDATE",
                    STAGE_CODE, 1, autoRepairCount, "prepare前自动补齐SKU和库存设置并同步WMS"));
        }
        if (blockingCount > 0) {
            result.getIssues().add(new MigrationDryRunIssue("MASTER_SKU_SNAPSHOT_NOT_CLOSED",
                    STAGE_CODE, SEVERITY_BLOCKING, blockingCount,
                    "补齐或确认SKU唯一来源、产品和计量单位后重新预演"));
        }
        return result;
    }

    @Override
    public MigrationSourceKind sourceKind() {
        return MigrationSourceKind.MASTER_SKU;
    }

    @Override
    public Set<Integer> supportedBillTypes() {
        return Set.of();
    }

    private MigrationSkuSourceDto toSourceDto(MigrationMasterSkuRecord record) {
        MigrationSkuSourceDto source = new MigrationSkuSourceDto();
        source.setSourceTable("pd_info_sku");
        source.setSourcePrimaryKey(String.valueOf(record.getSkuPdId()));
        source.setTenantId(record.getTenantId());
        source.setOrgId(record.getOrgId());
        source.setSourceEffectiveAt(record.getSourceEffectiveAt());
        source.setCandidateReasonCode("HISTORICAL_INVENTORY_REFERENCE");
        source.setCandidateReason("历史库存余额或库存动作引用");
        source.setInventoryReferenced(Boolean.TRUE);
        source.setInventoryReferenceCount(record.getInventoryReferenceCount());
        MigrationSkuInfoDto sku = new MigrationSkuInfoDto();
        sku.setPdId(record.getPdId());
        sku.setSkuPdId(record.getSkuPdId());
        sku.setPdCode(record.getPdCode());
        sku.setSkuCode(record.getSkuCode());
        sku.setProductName(record.getProductName());
        sku.setProductModel(record.getProductModel());
        sku.setSpecification(record.getSpecification());
        sku.setProductSpecification(record.getProductSpecification());
        sku.setReplenishSpecs(record.getReplenishSpecs());
        sku.setMeterUnitId(record.getMeterUnitId());
        sku.setMeterUnitNameCn(record.getMeterUnitNameCn());
        sku.setMeterUnitNameEn(record.getMeterUnitNameEn());
        sku.setMeterUnitSymbol(record.getMeterUnitSymbol());
        sku.setUnitName(record.getUnitName());
        sku.setExpiryEnabled(record.getExpiryEnabled());
        sku.setSnapshotDigest(migrationDigestService.digest(sku));
        source.setSku(sku);
        source.setRecordDigest(migrationDigestService.digest(source));
        return source;
    }
}



