package com.huake.erp.wms.migration.adapter;

import com.huake.erp.wms.api.dto.migration.MigrationPositionSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationWarehousePositionInfoDto;
import com.huake.erp.wms.migration.dao.MigrationMasterDataMapper;
import com.huake.erp.wms.migration.enums.MigrationSourceKind;
import com.huake.erp.wms.migration.model.MigrationDryRunIssue;
import com.huake.erp.wms.migration.model.MigrationMasterPositionRecord;
import com.huake.erp.wms.migration.model.MigrationSourceDryRunResult;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import com.huake.erp.wms.migration.service.MigrationDigestService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;

/**
 * 仓位主数据历史迁移来源适配器。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Component
public class MasterPositionSourceAdapter implements MigrationSourceStageAdapter {

    private static final String STAGE_CODE = "MASTER_POSITION";
    private static final int SEVERITY_BLOCKING = 2;
    private static final int SEVERITY_WARNING = 1;

    @Resource
    private MigrationMasterDataMapper migrationMasterDataMapper;

    @Resource
    private MigrationDigestService migrationDigestService;

    /**
     * 按仓位主键游标读取组织仓位。
     *
     * @param context        来源扫描上下文
     * @param lastPositionId 上一批最后仓位 ID
     * @param limit          批量大小
     * @return 仓位来源记录
     */
    public List<MigrationPositionSourceDto> scan(MigrationSourceScanContext context,
                                                 Long lastPositionId, Integer limit) {
        return migrationMasterDataMapper.selectMasterPositionRecords(lastPositionId, limit).stream().map(this::toSourceDto).toList();
    }

    /**
     * 对仓位所属仓库和必填编码做只读闭合检查。
     *
     * @param context 来源扫描上下文
     * @return dry-run结果
     */
    @Override
    public MigrationSourceDryRunResult dryRun(MigrationSourceScanContext context) {
        long candidateCount = migrationMasterDataMapper.countMasterPositions();
        long mismatchCount = migrationMasterDataMapper.countMasterPositionMismatches();
        long barcodeMismatchCount = migrationMasterDataMapper.countMasterPositionBarcodeMismatches();
        MigrationSourceDryRunResult result = new MigrationSourceDryRunResult();
        result.getCandidateCounts().put("MASTER_POSITION_CANDIDATES", candidateCount);
        if (mismatchCount > 0) {
            result.getIssues().add(new MigrationDryRunIssue("MASTER_POSITION_SNAPSHOT_NOT_CLOSED",
                    STAGE_CODE, SEVERITY_BLOCKING, mismatchCount,
                    "补齐仓位编码或所属仓库后重新预演"));
        }
        if (barcodeMismatchCount > 0) {
            result.getIssues().add(new MigrationDryRunIssue("MASTER_POSITION_BARCODE_PENDING_BACKFILL",
                    STAGE_CODE, SEVERITY_WARNING, barcodeMismatchCount,
                    "创建迁移批次时由 backfillBarcodes 自动补齐；补齐失败时不创建批次"));
        }
        return result;
    }

    @Override
    public MigrationSourceKind sourceKind() {
        return MigrationSourceKind.MASTER_POSITION;
    }

    @Override
    public Set<Integer> supportedBillTypes() {
        return Set.of();
    }

    private MigrationPositionSourceDto toSourceDto(MigrationMasterPositionRecord record) {
        if (record.getPositionBarcode() == null || record.getPositionBarcode().isBlank()) {
            throw new IllegalStateException("MASTER_POSITION_BARCODE_NOT_INITIALIZED:"
                    + record.getPositionId());
        }
        MigrationPositionSourceDto source = new MigrationPositionSourceDto();
        source.setSourceTable("sys_warehouse_position");
        source.setSourcePrimaryKey(String.valueOf(record.getPositionId()));
        source.setSourceEffectiveAt(record.getSourceEffectiveAt());
        source.setTenantId(record.getTenantId());
        source.setOrgId(record.getOrgId());
        source.setStatus(record.getStatus());
        source.setDeleted(Boolean.FALSE);
        MigrationWarehousePositionInfoDto position = new MigrationWarehousePositionInfoDto();
        position.setWarehouseId(record.getWarehouseId());
        position.setWarehouseCode(record.getWarehouseCode());
        position.setWarehouseName(record.getWarehouseName());
        position.setWarehouseType(record.getWarehouseType());
        position.setPositionId(record.getPositionId());
        position.setPositionCode(record.getPositionCode());
        position.setPositionBarcode(record.getPositionBarcode());
        position.setAreaCode(record.getAreaCode());
        position.setShelfCode(record.getShelfCode());
        position.setEnabled(record.getStatus() != null && record.getStatus() == 0);
        position.setDeleted(Boolean.FALSE);
        source.setWarehousePosition(position);
        source.setPositionDigest(migrationDigestService.digest(position));
        source.setRecordDigest(migrationDigestService.digest(source));
        return source;
    }
}
