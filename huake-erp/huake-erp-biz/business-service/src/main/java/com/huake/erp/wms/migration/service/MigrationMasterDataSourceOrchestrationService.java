package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.api.dto.migration.MigrationPositionSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationSkuSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationTableWatermarkDto;
import com.huake.erp.wms.api.dto.migration.MigrationWarehouseSourceDto;
import com.huake.erp.wms.migration.adapter.MasterPositionSourceAdapter;
import com.huake.erp.wms.migration.adapter.MasterSkuSourceAdapter;
import com.huake.erp.wms.migration.adapter.MasterWarehouseSourceAdapter;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.entity.WmsMigrationSourceFragment;
import com.huake.erp.wms.migration.model.MigrationMasterSkuCursor;
import com.huake.erp.wms.migration.model.MigrationSourceFragmentBuildCommand;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * ERP 主数据来源扫描和分片编排服务。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Service
public class MigrationMasterDataSourceOrchestrationService {

    private static final int FRAGMENT_LIMIT = 500;

    @Resource
    private MasterSkuSourceAdapter masterSkuSourceAdapter;

    @Resource
    private MasterWarehouseSourceAdapter masterWarehouseSourceAdapter;

    @Resource
    private MasterPositionSourceAdapter masterPositionSourceAdapter;

    @Resource
    private MigrationSourceFragmentPreparationService preparationService;

    @Resource
    private MigrationTableWatermarkService watermarkService;

    @Resource
    private WmsMigrationBatchMapper migrationBatchMapper;

    /**
     * 扫描 SKU 和仓库主数据并追加到 ERP 本地不可变来源分片。
     *
     * <p>该方法只读取 ERP 旧表并写入 ERP 迁移表，不调用 WMS 远程接口。</p>
     *
     * @param batchId         ERP 迁移批次 ID
     * @param context         来源扫描上下文
     * @param tableWatermarks 来源表水位
     * @return 本次新增来源分片
     */
    public List<WmsMigrationSourceFragment> prepare(Long batchId,
                                                    MigrationSourceScanContext context,
                                                    List<MigrationTableWatermarkDto> tableWatermarks) {
        // 迁移批次是全租户全局行（tenant_id=0/org_id=0），只按批次 ID 和切点时间校验，不按组织维度过滤。
        WmsMigrationBatch batch = migrationBatchMapper.selectMigrationBatchById(batchId);
        if (batch == null || !Objects.equals(batch.getSourceCutoffAt(), context.sourceCutoffAt())) {
            throw new IllegalArgumentException("MIGRATION_SOURCE_CUTOFF_MISMATCH");
        }
        List<MigrationSourceFragmentBuildCommand> commands = new ArrayList<>();
        appendSkuCommands(context, commands);
        appendWarehouseCommands(context, commands);
        appendPositionCommands(context, commands);
        List<MigrationTableWatermarkDto> effectiveWatermarks = tableWatermarks;
        if (effectiveWatermarks == null || effectiveWatermarks.isEmpty()) {
            effectiveWatermarks = watermarkService.capture(batch.getSourceCutoffAt(), batch.getSourceSnapshotRef());
        }
        return preparationService.append(batchId, commands, effectiveWatermarks);
    }

    private void appendSkuCommands(MigrationSourceScanContext context,
                                   List<MigrationSourceFragmentBuildCommand> commands) {
        String lastCursor = MigrationMasterSkuCursor.ZERO;
        long fragmentNo = 1L;
        while (true) {
            if (context.maxFragmentsPerStage() > 0 && fragmentNo > context.maxFragmentsPerStage()) {
                replaceFinalCommand(commands, "MASTER_SKU");
                return;
            }
            List<MigrationSkuSourceDto> records = masterSkuSourceAdapter.scan(context, lastCursor, FRAGMENT_LIMIT);
            if (records.isEmpty()) {
                if (fragmentNo == 1L) {
                    commands.add(new MigrationSourceFragmentBuildCommand("MASTER_SKU", 1L, true,
                            MigrationMasterSkuCursor.ZERO, MigrationMasterSkuCursor.ZERO, List.of(), 0));
                } else {
                    replaceFinalCommand(commands, "MASTER_SKU");
                }
                return;
            }
            MigrationSkuSourceDto last = records.get(records.size() - 1);
            String cursorEnd = last.getTenantId() + ":" + last.getOrgId() + ":"
                    + last.getSku().getSkuPdId();
            commands.add(new MigrationSourceFragmentBuildCommand("MASTER_SKU", fragmentNo,
                    records.size() < FRAGMENT_LIMIT, lastCursor, cursorEnd, records, 0));
            lastCursor = cursorEnd;
            fragmentNo++;
            if (records.size() < FRAGMENT_LIMIT) {
                return;
            }
        }
    }

    private void appendWarehouseCommands(MigrationSourceScanContext context,
                                         List<MigrationSourceFragmentBuildCommand> commands) {
        Long lastId = 0L;
        long fragmentNo = 1L;
        while (true) {
            if (context.maxFragmentsPerStage() > 0 && fragmentNo > context.maxFragmentsPerStage()) {
                replaceFinalCommand(commands, "MASTER_WAREHOUSE");
                return;
            }
            List<MigrationWarehouseSourceDto> records = masterWarehouseSourceAdapter.scan(context, lastId,
                    FRAGMENT_LIMIT);
            if (records.isEmpty()) {
                if (fragmentNo == 1L) {
                    commands.add(new MigrationSourceFragmentBuildCommand("MASTER_WAREHOUSE", 1L, true,
                            "0", "0", List.of(), 0));
                } else {
                    replaceFinalCommand(commands, "MASTER_WAREHOUSE");
                }
                return;
            }
            String cursorEnd = records.get(records.size() - 1).getSourcePrimaryKey();
            commands.add(new MigrationSourceFragmentBuildCommand("MASTER_WAREHOUSE", fragmentNo,
                    records.size() < FRAGMENT_LIMIT, String.valueOf(lastId), cursorEnd, records, 0));
            lastId = Long.valueOf(cursorEnd);
            fragmentNo++;
            if (records.size() < FRAGMENT_LIMIT) {
                return;
            }
        }
    }

    private void appendPositionCommands(MigrationSourceScanContext context,
                                        List<MigrationSourceFragmentBuildCommand> commands) {
        Long lastId = 0L;
        long fragmentNo = 1L;
        while (true) {
            if (context.maxFragmentsPerStage() > 0 && fragmentNo > context.maxFragmentsPerStage()) {
                replaceFinalCommand(commands, "MASTER_POSITION");
                return;
            }
            List<MigrationPositionSourceDto> records = masterPositionSourceAdapter.scan(context, lastId,
                    FRAGMENT_LIMIT);
            if (records.isEmpty()) {
                if (fragmentNo == 1L) {
                    commands.add(new MigrationSourceFragmentBuildCommand("MASTER_POSITION", 1L, true,
                            "0", "0", List.of(), 0));
                } else {
                    replaceFinalCommand(commands, "MASTER_POSITION");
                }
                return;
            }
            String cursorEnd = records.get(records.size() - 1).getSourcePrimaryKey();
            commands.add(new MigrationSourceFragmentBuildCommand("MASTER_POSITION", fragmentNo,
                    records.size() < FRAGMENT_LIMIT, String.valueOf(lastId), cursorEnd, records, 0));
            lastId = Long.valueOf(cursorEnd);
            fragmentNo++;
            if (records.size() < FRAGMENT_LIMIT) {
                return;
            }
        }
    }

    private void replaceFinalCommand(List<MigrationSourceFragmentBuildCommand> commands, String stageCode) {
        int index = commands.size() - 1;
        MigrationSourceFragmentBuildCommand previous = commands.get(index);
        if (!stageCode.equals(previous.stageCode())) {
            throw new IllegalStateException("MASTER_DATA_STAGE_ORDER_INVALID");
        }
        commands.set(index, new MigrationSourceFragmentBuildCommand(previous.stageCode(), previous.fragmentNo(),
                true, previous.sourceCursorStart(), previous.sourceCursorEnd(), previous.records(),
                previous.childRecordCount()));
    }
}

