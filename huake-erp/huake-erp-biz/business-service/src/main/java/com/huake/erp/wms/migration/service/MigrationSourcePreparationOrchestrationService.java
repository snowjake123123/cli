package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.wms.api.dto.migration.MigrationTableWatermarkDto;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.enums.MigrationPrepareMode;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * ERP 历史迁移来源阶段编排服务。
 *
 * <p>失败时保留原批次现场；人工续跑复用原身份和已固化阶段，
 * 不通过定时任务自动重试，也不伪造来源封存完成。</p>
 *
 * @author kimi0614
 * @since 2026-08-31
 */
@Slf4j
@Service
public class MigrationSourcePreparationOrchestrationService {

    /**
     * 来源生成与人工续跑共用全局锁，长页使用 watchdog 续期，避免多实例重复装配。
     */
    static final String SOURCE_PREPARATION_LOCK = "wms:migration:source-preparation";

    @Resource
    private WmsMigrationBatchMapper batchMapper;
    @Resource
    private MigrationWmsPrecheckService precheckService;
    @Resource
    private LegacyBatchInitializationService batchInitializationService;
    @Resource
    private MigrationMasterDataSourceOrchestrationService masterDataService;
    @Resource
    private MigrationLegacySourceOrchestrationService legacySourceService;
    @Resource
    private MigrationSourceFragmentDispatchService dispatchService;
    @Resource
    private MigrationTableWatermarkService watermarkService;
    @Resource
    private MigrationSourceFragmentPreparationService fragmentPreparationService;
    @Resource
    private MigrationLocalDiscardCleanupService localDiscardCleanupService;

    /**
     * 推进一个迁移批次的来源阶段；任一校准失败都会阻断当前批次。
     *
     * @param batchId ERP 迁移批次 ID
     */
    public void prepare(Long batchId) {
        if (!RedissonUtil.tryLock(SOURCE_PREPARATION_LOCK, 0, TimeUnit.SECONDS)) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        try {
            prepareUnderLock(batchId);
        } finally {
            RedissonUtil.unlock(SOURCE_PREPARATION_LOCK);
        }
    }

    /**
     * 在来源编排互斥锁内推进批次，预检查原身份确认后才允许生成分片。
     *
     * @param batchId ERP 迁移批次 ID
     */
    private void prepareUnderLock(Long batchId) {
        WmsMigrationBatch batch = batchMapper.selectOne(Wrappers.<WmsMigrationBatch>lambdaQuery()
                .eq(WmsMigrationBatch::getId, batchId)
                .eq(WmsMigrationBatch::getDeleteFlag, 0));
        if (batch == null) {
            return;
        }
        cleanupStaleInitializationBatches(batchId);
        if (batch.getSourceStatus() != null && (batch.getSourceStatus() == 4 || batch.getSourceStatus() == 5)) {
            // 失败批次保留现场，只允许人工续跑入口校验检查点后进入。
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        try {
            List<MigrationTableWatermarkDto> watermarks = watermarkService.capture(
                    batch.getSourceCutoffAt(), batch.getSourceSnapshotRef());
            if (batch.getSourceStatus() == null || batch.getSourceStatus() < 1
                    || !JHLongUtil.isNotNullOrZero(batch.getWmsMigrationBatchId())) {
                // 缺少远端身份时不能把本地状态 1 当成预检查成功，也不能重解释已经固化的分片。
                if (!JHLongUtil.isNotNullOrZero(batch.getWmsMigrationBatchId())
                        && batch.getSourceFragmentCount() != null && batch.getSourceFragmentCount() > 0) {
                    throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
                }
                if (batch.getSourceStatus() == null || batch.getSourceStatus() < 1) {
                    // 首次初始化后封存摘要；已封存批次不重新领取只允许初态的初始化控制行。
                    batchInitializationService.initialize(batchId, batch.getOperatorId(), batch.getPrepareMode());
                } else if (!"BATCH_INITIALIZATION_SEALED".equals(batch.getCurrentStageCode())
                        || batch.getLegacyBatchInitializationDigest() == null
                        || batch.getLegacyBatchInitializationDigest().isBlank()
                        || "AUTO-PENDING".equals(batch.getLegacyBatchInitializationDigest())) {
                    throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
                }
                precheckService.precheck(batchId);
                batch = reload(batchId);
            }
            int maxFragments = batch.getPrepareMode() == MigrationPrepareMode.SMOKE ? 1
                    : batch.getPrepareMode() == MigrationPrepareMode.SAMPLE ? 5 : 0;
            MigrationSourceScanContext context = new MigrationSourceScanContext(batch.getSourceCutoffAt(), maxFragments);
            // 仅在预检查完成、尚未进入分片发送阶段时生成来源分片；发送失败重试直接复用已固化分片。
            if (batch.getSourceStatus() != null && batch.getSourceStatus() == 1) {
                if (fragmentPreparationService.countMasterFragments(batchId) > 0) {
                    log.info("主数据来源分片已固化，续跑跳过主数据阶段，batchId={}", batchId);
                } else {
                    masterDataService.prepare(batchId, context, watermarks);
                }
                legacySourceService.prepare(batchId, context, watermarks);
            }
            batch = reload(batchId);
            if (batch.getSourceStatus() == null || batch.getSourceStatus() < 3) {
                if (batch.getPrepareMode() == MigrationPrepareMode.SOURCE_ONLY) {
                    log.info("SOURCE_ONLY 模式完成 ERP 来源生成，跳过 WMS 分片发送和封存，batchId={}", batchId);
                    return;
                }
                dispatchService.dispatch(batchId);
                dispatchService.seal(batchId);
            }
            log.info("历史迁移来源编排完成，batchId={}，sourceStatus=3", batchId);
        } catch (RuntimeException exception) {
            // 失败批次保留现场供排查，中间数据清场统一由 discard 接口触发。
            markBatchBlocked(batchId, exception);
            log.error("历史迁移来源编排失败，batchId={}", batchId, exception);
            throw exception;
        }
    }

    /**
     * 续跑一个被阻断的来源批次：重置阻断状态后按检查点从失败阶段继续。
     *
     * <p>仅适用于「候选/装配 SQL 修复」类不影响已生成数据的修复；改动来源生成口径
     * （formation 过滤、三层归属判定等）后必须走 discard 重新创建批次。</p>
     *
     * @param batchId ERP 迁移批次 ID
     */
    public void resume(Long batchId) {
        if (!RedissonUtil.tryLock(SOURCE_PREPARATION_LOCK, 0, TimeUnit.SECONDS)) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        try {
            resumeUnderLock(batchId);
        } finally {
            RedissonUtil.unlock(SOURCE_PREPARATION_LOCK);
        }
    }

    /**
     * 锁内恢复阻断批次，或恢复单独预检查成功后尚未开始来源生成的边界。
     *
     * @param batchId ERP 迁移批次 ID
     */
    private void resumeUnderLock(Long batchId) {
        WmsMigrationBatch batch = reload(batchId);
        if (batch == null) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        boolean precheckedBoundary = Integer.valueOf(1).equals(batch.getSourceStatus())
                && "BATCH_INITIALIZATION_SEALED".equals(batch.getCurrentStageCode())
                && Long.valueOf(0L).equals(batch.getSourceFragmentCount())
                && JHLongUtil.isNotNullOrZero(batch.getWmsMigrationBatchId());
        if (!Integer.valueOf(4).equals(batch.getSourceStatus()) && !precheckedBoundary) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        if (batch.getCurrentStageCode() == null || batch.getCurrentStageCode().isBlank()) {
            // 无续跑游标说明失败发生在阶段游标建立之前，续跑等价于从头重跑，必须 discard。
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        batch.setSourceStatus(1);
        batch.setRetryableFlag(1);
        batch.setLastErrorCode(null);
        batch.setLastErrorMessage(null);
        batch.setUpdateTime(LocalDateTime.now());
        batchMapper.updateById(batch);
        log.info("历史迁移来源批次续跑启动，batchId={}，completedStageCode={}", batchId, batch.getCurrentStageCode());
        prepareUnderLock(batchId);
    }

    /**
     * 收敛因进程中断遗留且超过保护时限的初始化批次。
     *
     * @param currentBatchId 当前准备批次 ID
     */
    private void cleanupStaleInitializationBatches(Long currentBatchId) {
        List<Long> staleBatchIds = batchMapper.selectStaleInitializationBatchIds(currentBatchId);
        for (Long staleBatchId : staleBatchIds) {
            try {
                localDiscardCleanupService.cleanup(staleBatchId);
                batchMapper.markInitializationStaleFailed(staleBatchId,
                        "初始化阶段超过30分钟未推进，已清理中间数据并阻断");
                log.warn("历史迁移初始化残留批次已清理并标记失败，batchId={}", staleBatchId);
            } catch (RuntimeException exception) {
                log.error("历史迁移初始化残留批次清理失败，batchId={}", staleBatchId, exception);
                throw exception;
            }
        }
    }

    private WmsMigrationBatch reload(Long batchId) {
        return batchMapper.selectOne(Wrappers.<WmsMigrationBatch>lambdaQuery()
                .eq(WmsMigrationBatch::getId, batchId)
                .eq(WmsMigrationBatch::getDeleteFlag, 0));
    }

    /**
     * 失败批次仅落阻断状态与错误信息以保留排查现场；本地中间数据不再自动清理，
     * 统一由 discard 接口处置。
     *
     * @param batchId   批次 ID
     * @param exception 编排失败异常
     */
    private void markBatchBlocked(Long batchId, RuntimeException exception) {
        WmsMigrationBatch batch = reload(batchId);
        if (batch == null) {
            return;
        }
        String message = exception.getMessage();
        batch.setSourceStatus(4);
        batch.setRetryableFlag(0);
        batch.setLastErrorCode("MIGRATION_SOURCE_PREPARATION_BLOCKED");
        batch.setLastErrorMessage(message == null ? exception.getClass().getSimpleName()
                : message.substring(0, Math.min(500, message.length())));
        batch.setUpdateTime(LocalDateTime.now());
        batchMapper.updateById(batch);
    }
}
