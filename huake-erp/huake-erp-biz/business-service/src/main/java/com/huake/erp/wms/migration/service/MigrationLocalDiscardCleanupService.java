package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * ERP 本地历史迁移废弃清理服务。
 *
 * @author kimi0614
 * @since 2026-08-26
 */
@Service
public class MigrationLocalDiscardCleanupService {

    @Resource
    private WmsMigrationBatchMapper migrationBatchMapper;

    @Resource
    private MigrationLocalDiscardCleanupTransactionService transactionService;

    /**
     * 清理当前 ERP 迁移批次的本地中间数据和成本结转证据。
     *
     * <p>批次主表保留作为审计证据；成本池、成本层、会计期间和游标因缺少可靠批次归属，
     * 本次不删除，避免误删迁移前已有状态。</p>
     *
     * @param migrationBatchId ERP 迁移批次 ID
     */
    public void cleanup(Long migrationBatchId) {
        // 历史批次初始化在来源编排后于独立事务提交，失败时必须显式删除其批次头和明细。
        WmsMigrationBatch migrationBatch = migrationBatchMapper.selectMigrationBatchById(migrationBatchId);
        if (migrationBatch != null && migrationBatch.getInitializationNo() != null) {
            // 只撤销本次初始化实际写入且仍与批次证据相等的业务字段，保留用户原有或后续修改值。
            String initializationNo = migrationBatch.getInitializationNo();
            transactionService.resetPurchaseBusinessBatchData(initializationNo);
            transactionService.resetProductionBusinessBatchData(initializationNo);
            transactionService.resetOutsourcingBusinessBatchData(initializationNo);
            transactionService.resetOtherBusinessBatchData(initializationNo);
            transactionService.deleteLegacyBatchData(initializationNo);
        }
        transactionService.cleanupMigrationEvidence(migrationBatchId);
    }
}

