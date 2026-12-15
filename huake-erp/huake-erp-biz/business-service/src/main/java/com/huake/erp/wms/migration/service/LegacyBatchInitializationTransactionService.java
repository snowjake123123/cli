package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.migration.dao.LegacyBatchInitializationMapper;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.model.LegacyBatchDetailWriteRow;
import com.huake.erp.wms.migration.model.LegacyBatchWriteBackRow;
import com.huake.erp.wms.migration.model.LegacySystemBatchWriteRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 历史批次初始化短事务执行器。
 *
 * <p>各写入和回填阶段独立提交，失败由批次清理服务按初始化编号补偿。</p>
 *
 * @author kimi0614
 * @since 2026-09-01
 */
@Service
@RequiredArgsConstructor
public class LegacyBatchInitializationTransactionService {

    private final WmsMigrationBatchMapper batchMapper;
    private final LegacyBatchInitializationMapper initializationMapper;

    /**
     * 在短事务中领取全局初始化执行权。
     *
     * @param batchId 迁移批次 ID
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void claim(Long batchId) {
        if (batchMapper.selectGlobalInitializationAnchor() == null) {
            throw new IllegalStateException("LEGACY_BATCH_INITIALIZATION_ANCHOR_MISSING");
        }
        Long blockingBatchId = batchMapper.selectBlockingInitializedBatchId(batchId);
        if (blockingBatchId != null) {
            throw new IllegalStateException("LEGACY_BATCH_INITIALIZATION_ALREADY_ACTIVE:" + blockingBatchId);
        }
        if (batchMapper.claimBatchInitialization(batchId) != 1) {
            throw new IllegalStateException("LEGACY_BATCH_INITIALIZATION_CLAIM_CONFLICT:" + batchId);
        }
    }

    /**
     * 提交一个系统批次头分块。
     *
     * @param batchId 迁移批次 ID
     * @param rows    批次头分块
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void insertSystemBatchChunk(Long batchId, List<LegacySystemBatchWriteRow> rows) {
        initializationMapper.insertSystemBatches(rows);
        updateStage(batchId, "BATCH_INITIALIZATION_HEADERS_WRITTEN");
    }

    /**
     * 提交一个批次明细分块。
     *
     * @param batchId 迁移批次 ID
     * @param rows    明细分块
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void insertBatchDetailChunk(Long batchId, List<LegacyBatchDetailWriteRow> rows) {
        initializationMapper.insertBatchDetails(rows);
        updateStage(batchId, "BATCH_INITIALIZATION_DETAILS_WRITTEN");
    }

    /**
     * 按已解析的目标主键回填采购入库批次字段。
     *
     * @param batchId 迁移批次 ID
     * @param rows    当前页的回填目标
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void writeBackPurchaseChunk(Long batchId, List<LegacyBatchWriteBackRow> rows) {
        initializationMapper.writeBackPurchaseProducts(rows);
        writeBackPurchasePositions(rows);
        updateStage(batchId, "BATCH_INITIALIZATION_PURCHASE_WRITEBACK_COMPLETED");
    }

    /**
     * 按已解析的目标主键回填生产入库批次字段。
     *
     * @param batchId 迁移批次 ID
     * @param rows    当前页的回填目标
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void writeBackProductionChunk(Long batchId, List<LegacyBatchWriteBackRow> rows) {
        initializationMapper.writeBackProductionProducts(rows);
        writeBackProductionPositions(rows);
        updateStage(batchId, "BATCH_INITIALIZATION_PRODUCTION_WRITEBACK_COMPLETED");
    }

    /**
     * 按已解析的目标主键回填委外入库批次字段。
     *
     * @param batchId 迁移批次 ID
     * @param rows    当前页的回填目标
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void writeBackOutsourcingChunk(Long batchId, List<LegacyBatchWriteBackRow> rows) {
        initializationMapper.writeBackOutsourcingProducts(rows);
        writeBackOutsourcingPositions(rows);
        updateStage(batchId, "BATCH_INITIALIZATION_OUTSOURCING_WRITEBACK_COMPLETED");
    }

    /**
     * 按已解析的目标主键回填其他入库批次字段。
     *
     * @param batchId 迁移批次 ID
     * @param rows    当前页的回填目标
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void writeBackOtherChunk(Long batchId, List<LegacyBatchWriteBackRow> rows) {
        initializationMapper.writeBackOtherProducts(rows);
        writeBackOtherPositions(rows);
        updateStage(batchId, "BATCH_INITIALIZATION_OTHER_WRITEBACK_COMPLETED");
    }

    private void writeBackPurchasePositions(List<LegacyBatchWriteBackRow> rows) {
        List<LegacyBatchWriteBackRow> positionRows = selectPositionRows(rows);
        if (!positionRows.isEmpty()) {
            initializationMapper.writeBackPurchasePositions(positionRows);
        }
    }

    private void writeBackProductionPositions(List<LegacyBatchWriteBackRow> rows) {
        List<LegacyBatchWriteBackRow> positionRows = selectPositionRows(rows);
        if (!positionRows.isEmpty()) {
            initializationMapper.writeBackProductionPositions(positionRows);
        }
    }

    private void writeBackOutsourcingPositions(List<LegacyBatchWriteBackRow> rows) {
        List<LegacyBatchWriteBackRow> positionRows = selectPositionRows(rows);
        if (!positionRows.isEmpty()) {
            initializationMapper.writeBackOutsourcingPositions(positionRows);
        }
    }

    private void writeBackOtherPositions(List<LegacyBatchWriteBackRow> rows) {
        List<LegacyBatchWriteBackRow> positionRows = selectPositionRows(rows);
        if (!positionRows.isEmpty()) {
            initializationMapper.writeBackOtherPositions(positionRows);
        }
    }

    /**
     * 仅更新实际存在的仓位选择行，避免生成无意义的主键 0 更新。
     */
    private List<LegacyBatchWriteBackRow> selectPositionRows(List<LegacyBatchWriteBackRow> rows) {
        return rows.stream()
                .filter(row -> row.getTargetPositionRecordId() != null && row.getTargetPositionRecordId() > 0)
                .collect(Collectors.toList());
    }

    /**
     * 校验回填并封存初始化数据。
     *
     * @param batchId          迁移批次 ID
     * @param initializationNo 初始化编号
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void verifyAndSeal(Long batchId, String initializationNo) {
        if (initializationMapper.countWriteBackMismatches(initializationNo) > 0) {
            throw new IllegalStateException("LEGACY_BATCH_WRITEBACK_CONFLICT");
        }
        initializationMapper.markWriteBackCompleted(initializationNo);
        if (initializationMapper.countUnclosedDetails(initializationNo) > 0) {
            throw new IllegalStateException("LEGACY_BATCH_WRITEBACK_NOT_CLOSED");
        }
        LocalDateTime sealedAt = LocalDateTime.now();
        initializationMapper.sealDetails(initializationNo, sealedAt);
        initializationMapper.sealBatches(initializationNo, sealedAt);
        updateStage(batchId, "BATCH_INITIALIZATION_SEALED");
    }

    private void updateStage(Long batchId, String stageCode) {
        WmsMigrationBatch batch = batchMapper.selectMigrationBatchById(batchId);
        if (batch == null) {
            throw new IllegalStateException("MIGRATION_BATCH_NOT_FOUND:" + batchId);
        }
        batch.setCurrentStageCode(stageCode);
        batch.setUpdateTime(LocalDateTime.now());
        batchMapper.updateById(batch);
    }
}
