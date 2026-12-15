package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.wms.api.dto.migration.MigrationPrecheckRespDto;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.concurrent.TimeUnit;

/**
 * ERP 历史迁移 WMS 预检查编排服务。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Service
public class MigrationWmsPrecheckService {

    @Resource
    private WmsMigrationBatchMapper migrationBatchMapper;

    @Resource
    private MigrationWmsGateway migrationWmsGateway;

    /**
     * 调用 WMS 预检查并保存远端批次身份；不发送来源分片、不执行库存回放。
     *
     * @param batchId ERP 批次 ID
     * @return WMS 预检查响应
     */
    public MigrationPrecheckRespDto precheck(Long batchId) {
        if (!RedissonUtil.tryLock(MigrationSourcePreparationOrchestrationService.SOURCE_PREPARATION_LOCK,
                0, TimeUnit.SECONDS)) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        try {
            return precheckUnderLock(batchId);
        } finally {
            RedissonUtil.unlock(MigrationSourcePreparationOrchestrationService.SOURCE_PREPARATION_LOCK);
        }
    }

    /**
     * 与来源编排共用互斥锁，防止独立预检查用旧控制行覆盖来源生成进度。
     *
     * @param batchId ERP 批次 ID
     * @return 原身份的 WMS 预检查响应
     */
    private MigrationPrecheckRespDto precheckUnderLock(Long batchId) {
        if (!JHLongUtil.isNotNullOrZero(batchId)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        WmsMigrationBatch batch = migrationBatchMapper.selectMigrationBatchById(batchId);
        if (batch == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if ((batch.getSourceStatus() != null && batch.getSourceStatus() != 0 && batch.getSourceStatus() != 1
                && batch.getSourceStatus() != 4 && batch.getSourceStatus() != 5)
                || (batch.getSourceFragmentCount() != null && batch.getSourceFragmentCount() > 0)
                || !"BATCH_INITIALIZATION_SEALED".equals(batch.getCurrentStageCode())
                || batch.getLegacyBatchInitializationDigest() == null
                || batch.getLegacyBatchInitializationDigest().isBlank()
                || "AUTO-PENDING".equals(batch.getLegacyBatchInitializationDigest())) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        try {
            MigrationPrecheckRespDto response = migrationWmsGateway.precheck(batch);
            batch.setWmsMigrationBatchId(response.getMigrationBatchId());
            batch.setMigrationBatchNo(response.getMigrationBatchNo());
            batch.setRuleVersion(response.getRuleVersion());
            batch.setCheckpointPayload(JSON.toJSONString(response.getScopes()));
            batch.setSourceStatus(1);
            batch.setUpdateBy(batch.getOperatorId());
            batch.setLastErrorCode(null);
            batch.setLastErrorMessage(null);
            migrationBatchMapper.updateById(batch);
            return response;
        } catch (RuntimeException exception) {
            markRemoteFailure(batch, exception);
            throw exception;
        }
    }

    private void markRemoteFailure(WmsMigrationBatch batch, RuntimeException exception) {
        batch.setSourceStatus(5);
        batch.setLastErrorCode("WMS_PRECHECK_RESULT_UNKNOWN");
        String message = exception.getMessage();
        batch.setLastErrorMessage(message == null ? exception.getClass().getSimpleName()
                : message.substring(0, Math.min(message.length(), 500)));
        batch.setUpdateBy(batch.getOperatorId());
        migrationBatchMapper.updateById(batch);
    }
}

