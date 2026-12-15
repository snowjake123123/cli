package com.huake.erp.wms.migration.adapter;

import com.huake.erp.wms.api.dto.migration.MigrationWarehouseSourceDto;
import com.huake.erp.wms.migration.dao.MigrationMasterDataMapper;
import com.huake.erp.wms.migration.enums.MigrationSourceKind;
import com.huake.erp.wms.migration.model.MigrationDryRunIssue;
import com.huake.erp.wms.migration.model.MigrationMasterWarehouseRecord;
import com.huake.erp.wms.migration.model.MigrationSourceDryRunResult;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import com.huake.erp.wms.migration.service.MigrationDigestService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;

/**
 * 组织仓库主数据历史迁移来源适配器。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Component
public class MasterWarehouseSourceAdapter implements MigrationSourceStageAdapter {

    private static final String STAGE_CODE = "MASTER_WAREHOUSE";
    private static final int SEVERITY_BLOCKING = 2;
    private static final int SEVERITY_WARNING = 1;

    @Resource
    private MigrationMasterDataMapper migrationMasterDataMapper;

    @Resource
    private MigrationDigestService migrationDigestService;

    /**
     * 按仓库主键游标读取组织全部仓库。
     *
     * @param context         来源扫描上下文
     * @param lastWarehouseId 上一批最后仓库 ID
     * @param limit           批量大小
     * @return 仓库来源记录
     */
    public List<MigrationWarehouseSourceDto> scan(MigrationSourceScanContext context,
                                                  Long lastWarehouseId, Integer limit) {
        return migrationMasterDataMapper.selectMasterWarehouseRecords(lastWarehouseId, limit).stream().map(this::toSourceDto).toList();
    }

    @Override
    public MigrationSourceDryRunResult dryRun(MigrationSourceScanContext context) {
        long candidateCount = migrationMasterDataMapper.countMasterWarehouses();
        long mismatchCount = migrationMasterDataMapper.countMasterWarehouseMismatches();
        long barcodeMismatchCount = migrationMasterDataMapper.countMasterWarehouseBarcodeMismatches();
        MigrationSourceDryRunResult result = new MigrationSourceDryRunResult();
        result.getCandidateCounts().put("MASTER_WAREHOUSE_CANDIDATES", candidateCount);
        if (mismatchCount > 0) {
            result.getIssues().add(new MigrationDryRunIssue("MASTER_WAREHOUSE_SNAPSHOT_NOT_CLOSED",
                    STAGE_CODE, SEVERITY_BLOCKING, mismatchCount,
                    "补齐仓库编码、名称、类型和状态后重新预演"));
        }
        if (barcodeMismatchCount > 0) {
            result.getIssues().add(new MigrationDryRunIssue("MASTER_WAREHOUSE_BARCODE_PENDING_BACKFILL",
                    STAGE_CODE, SEVERITY_WARNING, barcodeMismatchCount,
                    "创建迁移批次时由 backfillBarcodes 自动补齐；补齐失败时不创建批次"));
        }
        return result;
    }

    @Override
    public MigrationSourceKind sourceKind() {
        return MigrationSourceKind.MASTER_WAREHOUSE;
    }

    @Override
    public Set<Integer> supportedBillTypes() {
        return Set.of();
    }

    private MigrationWarehouseSourceDto toSourceDto(MigrationMasterWarehouseRecord record) {
        if (record.getWarehouseBarcode() == null || record.getWarehouseBarcode().isBlank()) {
            throw new IllegalStateException("MASTER_WAREHOUSE_BARCODE_NOT_INITIALIZED:"
                    + record.getWarehouseId());
        }
        MigrationWarehouseSourceDto source = new MigrationWarehouseSourceDto();
        source.setSourceTable("sys_warehouse");
        source.setSourcePrimaryKey(String.valueOf(record.getWarehouseId()));
        source.setSourceEffectiveAt(record.getSourceEffectiveAt());
        source.setTenantId(record.getTenantId());
        source.setWarehouseId(record.getWarehouseId());
        source.setOrgId(record.getOrgId());
        source.setWarehouseCode(record.getWarehouseCode());
        source.setWarehouseName(record.getWarehouseName());
        source.setWarehouseBarcode(record.getWarehouseBarcode());
        source.setPositionEnabled(record.getPositionEnabled());
        source.setWarehouseType(record.getWarehouseType());
        source.setStatus(record.getStatus());
        source.setDeleted(record.getDeleted());
        source.setWarehouseDigest(migrationDigestService.digest(source));
        source.setRecordDigest(migrationDigestService.digest(source));
        return source;
    }
}
