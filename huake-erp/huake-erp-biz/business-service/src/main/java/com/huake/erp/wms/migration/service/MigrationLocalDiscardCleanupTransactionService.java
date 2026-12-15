package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.huake.erp.wms.migration.dao.LegacyBatchInitializationMapper;
import com.huake.erp.wms.migration.dao.MigrationCostSettlementMapper;
import com.huake.erp.wms.migration.dao.WmsMigrationCostFragmentMapper;
import com.huake.erp.wms.migration.dao.WmsMigrationIssueMapper;
import com.huake.erp.wms.migration.dao.WmsMigrationSourceFragmentMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationCostFragment;
import com.huake.erp.wms.migration.entity.WmsMigrationIssue;
import com.huake.erp.wms.migration.entity.WmsMigrationSourceFragment;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 历史迁移失败补偿短事务执行器。
 *
 * @author kimi0614
 * @since 2026-09-01
 */
@Service
@RequiredArgsConstructor
public class MigrationLocalDiscardCleanupTransactionService {

    private final LegacyBatchInitializationMapper initializationMapper;
    private final WmsMigrationSourceFragmentMapper sourceFragmentMapper;
    private final WmsMigrationCostFragmentMapper costFragmentMapper;
    private final WmsMigrationIssueMapper issueMapper;
    private final MigrationCostSettlementMapper costSettlementMapper;

    /**
     * 撤销本次初始化写入的业务批次字段并删除历史批次中间数据。
     *
     * @param initializationNo 初始化编号
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void resetPurchaseBusinessBatchData(String initializationNo) {
        initializationMapper.resetPurchaseBusinessBatchData(initializationNo);
    }

    /**
     * 撤销本次初始化写入的生产入库批次字段。
     *
     * @param initializationNo 初始化编号
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void resetProductionBusinessBatchData(String initializationNo) {
        initializationMapper.resetProductionBusinessBatchData(initializationNo);
    }

    /**
     * 撤销本次初始化写入的委外入库批次字段。
     *
     * @param initializationNo 初始化编号
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void resetOutsourcingBusinessBatchData(String initializationNo) {
        initializationMapper.resetOutsourcingBusinessBatchData(initializationNo);
    }

    /**
     * 撤销本次初始化写入的其它入库批次字段。
     *
     * @param initializationNo 初始化编号
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void resetOtherBusinessBatchData(String initializationNo) {
        initializationMapper.resetOtherBusinessBatchData(initializationNo);
    }

    /**
     * 删除本次初始化写入的批次头和来源明细。
     *
     * @param initializationNo 初始化编号
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void deleteLegacyBatchData(String initializationNo) {
        initializationMapper.deleteLegacyBatchDetails(initializationNo);
        initializationMapper.deleteLegacySystemBatches(initializationNo);
    }

    /**
     * 删除指定迁移批次的来源、成本和问题中间数据。
     *
     * @param migrationBatchId 迁移批次 ID
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void cleanupMigrationEvidence(Long migrationBatchId) {
        sourceFragmentMapper.delete(Wrappers.<WmsMigrationSourceFragment>lambdaQuery()
                .eq(WmsMigrationSourceFragment::getMigrationBatchId, migrationBatchId));
        costFragmentMapper.delete(Wrappers.<WmsMigrationCostFragment>lambdaQuery()
                .eq(WmsMigrationCostFragment::getMigrationBatchId, migrationBatchId));
        issueMapper.delete(Wrappers.<WmsMigrationIssue>lambdaQuery()
                .eq(WmsMigrationIssue::getMigrationBatchId, migrationBatchId));
        costSettlementMapper.deleteByReplayBatchId(migrationBatchId);
    }
}
