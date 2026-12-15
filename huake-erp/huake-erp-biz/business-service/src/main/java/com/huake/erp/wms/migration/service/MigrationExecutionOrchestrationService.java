package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.migration.MigrationExecuteReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationExecuteRespDto;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.model.MigrationExecuteRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * ERP 历史迁移执行受理编排服务。
 *
 * <p>本服务只负责校验本地批次、固化原始请求并调用 WMS execute；库存回放仍由 WMS 后台任务执行。</p>
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Service
public class MigrationExecutionOrchestrationService {

    @Resource
    private WmsMigrationBatchMapper batchMapper;

    @Resource
    private MigrationDigestService digestService;

    @Resource
    private MigrationWmsGateway wmsGateway;

    /**
     * 受理历史迁移执行。
     *
     * @param request 执行请求
     * @return WMS 执行受理结果
     */
    public MigrationExecuteRespDto execute(MigrationExecuteRequest request) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        if (user == null || request == null || !JHLongUtil.isNotNullOrZero(request.getBatchId())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        WmsMigrationBatch batch = batchMapper.selectMigrationBatchById(request.getBatchId());
        log.info("EXEC-DEBUG batchId={} batchNull={} srcStatus={} wmsBid={} digestNull={} digestBlank={} reviewer={} user={}",
                request.getBatchId(), batch == null,
                batch == null ? null : batch.getSourceStatus(),
                batch == null ? null : batch.getWmsMigrationBatchId(),
                batch == null ? null : batch.getSourceManifestDigest() == null,
                batch == null ? null : batch.getSourceManifestDigest().isBlank(),
                batch == null ? null : batch.getReviewerId(),
                user.getUserId());
        if (batch == null
                || !Objects.equals(batch.getSourceStatus(), 3)
                || !JHLongUtil.isNotNullOrZero(batch.getWmsMigrationBatchId())
                || batch.getSourceManifestDigest() == null
                || batch.getSourceManifestDigest().isBlank()) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        if (batch.getPrepareMode() == null || !"FULL".equals(batch.getPrepareMode().name())) {
            throw new ServiceException(new ErrorCodeModel(400, "仅 FULL 模式批次允许正式回放"));
        }
        Long reviewerId = batch.getReviewerId();
        if (!JHLongUtil.isNotNullOrZero(reviewerId) || Objects.equals(user.getUserId(), reviewerId)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        MigrationExecuteReqDto remote = null;
        // 失败批次续跑必须复用首次固化的完整报文；重新使用当前登录人或备注生成摘要会被 WMS
        // 判定为同一 operationId 的摘要冲突。只要报文已固化就原样复用，不能以 retryableFlag
        // 作为前置条件：受理成功后 retryableFlag 被置 0，而执行中的失败发生在 WMS 侧，此时
        // ERP 侧仍为 0，若据此重建报文会因 operatorId 变化导致摘要不一致（51067）。
        if (batch.getExecuteOperationId() != null && batch.getExecuteRequestDigest() != null
                && batch.getExecuteRequestPayload() != null) {
            try {
                remote = JSON.parseObject(batch.getExecuteRequestPayload(), MigrationExecuteReqDto.class);
            } catch (RuntimeException parseException) {
                log.warn("失败批次执行报文解析失败，将重新构造，erpBatchId={}", batch.getId(), parseException);
            }
        }
        if (remote == null) {
            remote = new MigrationExecuteReqDto();
            remote.setOperationId(digestService.stableOperationId("MIG-EXE", java.util.Map.of(
                    "batchId", batch.getId(), "wmsBatchId", batch.getWmsMigrationBatchId(),
                    "sourceManifestDigest", batch.getSourceManifestDigest())));
            remote.setMigrationBatchId(batch.getWmsMigrationBatchId());
            remote.setOrgId(batch.getOrgId());
            remote.setSourceManifestDigest(batch.getSourceManifestDigest());
            remote.setOperatorId(user.getUserId());
            remote.setReviewerId(reviewerId);
            remote.setTicketNo(request.getTicketNo() == null ? batch.getTicketNo() : request.getTicketNo());
            remote.setReasonRemark(request.getReasonRemark() == null ? batch.getReasonRemark() : request.getReasonRemark());
            remote.setRequestDigest(digestService.digestRequest(remote, "requestDigest"));
        }
        batch.setExecuteOperationId(remote.getOperationId());
        batch.setExecuteRequestDigest(remote.getRequestDigest());
        batch.setExecuteRequestPayload(JSON.toJSONString(remote));
        batch.setUpdateBy(user.getUserId());
        batchMapper.updateById(batch);
        log.info("开始调用 WMS 历史迁移执行，erpBatchId={}，wmsBatchId={}，operationId={}", batch.getId(),
                batch.getWmsMigrationBatchId(), remote.getOperationId());
        try {
            MigrationExecuteRespDto response = wmsGateway.execute(remote);
            batch.setOrchestrationStatus(3);
            if (response.getCheckpointStageCode() != null) {
                batch.setCurrentStageCode(response.getCheckpointStageCode());
            }
            if (response.getCheckpoint() != null) {
                // checkpoint 必须保留 WMS 的“阶段|游标”语义，不能只保存阶段数字，否则 ERP
                // 后续状态查询和重试无法定位到同一来源游标。
                batch.setCheckpoint(formatCheckpoint(response));
            }
            batch.setRetryableFlag(0);
            batch.setLastErrorCode(null);
            batch.setLastErrorMessage(null);
            batch.setUpdateBy(user.getUserId());
            batchMapper.updateById(batch);
            return response;
        } catch (RuntimeException exception) {
            batch.setRetryableFlag(1);
            batch.setLastErrorCode("WMS_EXECUTE_RESULT_UNKNOWN");
            String message = exception.getMessage();
            batch.setLastErrorMessage(message == null ? exception.getClass().getSimpleName()
                    : message.substring(0, Math.min(message.length(), 500)));
            batch.setUpdateBy(user.getUserId());
            batchMapper.updateById(batch);
            throw exception;
        }
    }

    private String formatCheckpoint(MigrationExecuteRespDto response) {
        String stage = response.getCheckpointStageCode();
        Long cursor = response.getCheckpointFragmentNo();
        if (stage != null && !stage.isBlank()) {
            return stage + "|" + (cursor == null ? 0L : cursor);
        }
        return response.getCheckpoint() + "|" + (cursor == null ? 0L : cursor);
    }
}

