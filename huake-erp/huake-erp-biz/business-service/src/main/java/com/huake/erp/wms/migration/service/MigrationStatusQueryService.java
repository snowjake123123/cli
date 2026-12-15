package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.migration.MigrationStatusReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationStatusRespDto;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.model.MigrationStatusResponse;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * ERP 历史迁移状态查询服务。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Service
public class MigrationStatusQueryService {

    @Resource
    private WmsMigrationBatchMapper migrationBatchMapper;

    @Resource
    private MigrationWmsGateway migrationWmsGateway;

    /**
     * 读取本地批次状态并合并 WMS 当前状态，不推进迁移状态。
     *
     * @param batchId 迁移批次 ID
     * @return 状态摘要
     */
    public MigrationStatusResponse getStatus(Long batchId) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (simpleUser == null || !JHLongUtil.isNotNullOrZero(batchId)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        WmsMigrationBatch batch = migrationBatchMapper.selectOne(Wrappers.<WmsMigrationBatch>lambdaQuery()
                .eq(WmsMigrationBatch::getId, batchId)
                .eq(WmsMigrationBatch::getDeleteFlag, 0));
        if (batch == null) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        MigrationStatusResponse response = toResponse(batch);
        if (JHLongUtil.isNotNullOrZero(batch.getWmsMigrationBatchId())) {
            MigrationStatusReqDto request = new MigrationStatusReqDto();
            request.setMigrationBatchId(batch.getWmsMigrationBatchId());
            request.setOrgId(batch.getOrgId());
            MigrationStatusRespDto remote = migrationWmsGateway.status(request);
            validateRemote(batch, remote);
            mergeRemote(response, remote);
        }
        response.setContinueAllowed(isContinueAllowed(response));
        response.setDiscardAllowed(isDiscardAllowed(response));
        response.setFallbackAllowed(isFallbackAllowed());
        return response;
    }

    private MigrationStatusResponse toResponse(WmsMigrationBatch batch) {
        MigrationStatusResponse response = new MigrationStatusResponse();
        response.setBatchId(batch.getId());
        response.setMigrationType(batch.getMigrationType());
        response.setPrepareMode(batch.getPrepareMode());
        response.setReleaseId(batch.getReleaseId());
        response.setCutoverId(batch.getCutoverId());
        response.setSourceStatus(batch.getSourceStatus());
        response.setOrchestrationStatus(batch.getOrchestrationStatus());
        response.setCurrentStageCode(batch.getCurrentStageCode());
        response.setCheckpoint(batch.getCheckpoint());
        response.setSourceFragmentCount(batch.getSourceFragmentCount());
        response.setWmsMigrationBatchId(batch.getWmsMigrationBatchId());
        response.setWmsCostFactDigest(batch.getCostFactDigest());
        response.setWmsCostResultDigest(batch.getCostResultDigest());
        response.setLastErrorCode(batch.getLastErrorCode());
        response.setLastErrorMessage(batch.getLastErrorMessage());
        response.setStartedAt(batch.getStartedAt());
        response.setCompletedAt(batch.getCompletedAt());
        response.setUpdateTime(batch.getUpdateTime());
        return response;
    }

    private void mergeRemote(MigrationStatusResponse target, MigrationStatusRespDto remote) {
        target.setWmsStatus(remote.getStatus());
        target.setWmsCheckpoint(remote.getCheckpoint());
        target.setWmsCheckpointStageCode(remote.getCheckpointStageCode());
        target.setWmsProcessedCount(remote.getProcessedCount());
        target.setWmsIssueCount(remote.getIssueCount());
        target.setWmsBlockingIssueCount(remote.getBlockingIssueCount());
        target.setWmsRetryableFlag(remote.getRetryableFlag());
        target.setWmsRollbackEligibleFlag(remote.getRollbackEligibleFlag());
        target.setWmsCostFactDigest(remote.getCostFactDigest());
        target.setWmsCostResultDigest(remote.getCostResultDigest());
        if (remote.getLastErrorCode() != null) {
            target.setLastErrorCode(remote.getLastErrorCode());
            target.setLastErrorMessage(remote.getLastErrorMessage());
        } else {
            // WMS 实时状态无错误时清除 ERP 上一次结果未知的陈旧快照，避免误显示为当前失败。
            target.setLastErrorCode(null);
            target.setLastErrorMessage(null);
        }
    }

    /**
     * 校验 WMS 状态快照必须属于当前批次且具备推进判断所需字段。
     */
    private void validateRemote(WmsMigrationBatch batch, MigrationStatusRespDto remote) {
        if (remote == null || !batch.getWmsMigrationBatchId().equals(remote.getMigrationBatchId())
                || remote.getStatus() == null || remote.getCheckpoint() == null
                || remote.getCheckpoint() < 0 || remote.getIssueCount() == null
                || remote.getBlockingIssueCount() == null || remote.getBlockingIssueCount() < 0
                || remote.getIssueCount() < 0 || remote.getBlockingIssueCount() > remote.getIssueCount()) {
            throw new IllegalStateException("MIGRATION_STATUS_RESPONSE_INVALID:erpBatchId=" + batch.getId()
                    + ",expectedWmsBatchId=" + batch.getWmsMigrationBatchId()
                    + ",actualWmsBatchId=" + (remote == null ? null : remote.getMigrationBatchId())
                    + ",status=" + (remote == null ? null : remote.getStatus())
                    + ",checkpoint=" + (remote == null ? null : remote.getCheckpoint())
                    + ",issueCount=" + (remote == null ? null : remote.getIssueCount())
                    + ",blockingIssueCount=" + (remote == null ? null : remote.getBlockingIssueCount()));
        }
    }

    private boolean isContinueAllowed(MigrationStatusResponse response) {
        return (response.getWmsBlockingIssueCount() == null || response.getWmsBlockingIssueCount() == 0L)
                && !Boolean.FALSE.equals(response.getWmsRetryableFlag());
    }

    private boolean isDiscardAllowed(MigrationStatusResponse response) {
        return Boolean.TRUE.equals(response.getWmsRollbackEligibleFlag());
    }

    private boolean isFallbackAllowed() {
        // 普通迁移状态接口不提供 PONR 后直接切回旧库存的能力。
        return false;
    }
}

