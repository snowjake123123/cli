package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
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
 * ERP 历史迁移结果未知恢复服务。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Service
public class MigrationRecoveryService {

    @Resource
    private WmsMigrationBatchMapper batchMapper;
    @Resource
    private MigrationWmsGateway wmsGateway;
    @Resource
    private MigrationStatusQueryService statusQueryService;

    /**
     * 使用原 WMS 批次和执行操作号查询真实状态，并只回写 ERP 编排快照。
     *
     * @param batchId ERP 批次 ID
     * @return 恢复后的状态
     */
    public MigrationStatusResponse recover(Long batchId) {
        if (!JHLongUtil.isNotNullOrZero(batchId)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        WmsMigrationBatch batch = batchMapper.selectMigrationBatchById(batchId);
        if (batch == null || !JHLongUtil.isNotNullOrZero(batch.getWmsMigrationBatchId())) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        MigrationStatusReqDto request = new MigrationStatusReqDto();
        request.setMigrationBatchId(batch.getWmsMigrationBatchId());
        request.setOrgId(batch.getOrgId());
        MigrationStatusRespDto remote = wmsGateway.status(request);
        if (remote == null || !batch.getWmsMigrationBatchId().equals(remote.getMigrationBatchId())) {
            throw new IllegalStateException("MIGRATION_RECOVERY_STATUS_INVALID:" + batchId);
        }
        batch.setOrchestrationStatus(remote.getStatus());
        batch.setCurrentStageCode(remote.getCheckpointStageCode());
        batch.setCheckpoint(String.valueOf(remote.getCheckpoint()));
        batch.setRetryableFlag(Boolean.TRUE.equals(remote.getRetryableFlag()) ? 1 : 0);
        batch.setLastErrorCode(remote.getLastErrorCode());
        batch.setLastErrorMessage(remote.getLastErrorMessage());
        batch.setCheckpointPayload(JSON.toJSONString(remote));
        batch.setUpdateBy(resolveUpdateBy(batch));
        batchMapper.updateById(batch);
        return statusQueryService.getStatus(batchId);
    }

    /**
     * 解析恢复回写操作人；调度线程没有登录上下文时回退批次操作人，保证恢复链路不依赖 HTTP 登录态。
     *
     * @param batch ERP 迁移批次
     * @return 回写操作人 ID
     */
    private Long resolveUpdateBy(WmsMigrationBatch batch) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return user == null || user.getUserId() == null ? batch.getOperatorId() : user.getUserId();
    }
}

