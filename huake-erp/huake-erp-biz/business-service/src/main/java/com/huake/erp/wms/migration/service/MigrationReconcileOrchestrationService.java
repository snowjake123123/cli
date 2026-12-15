package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.wms.api.dto.migration.MigrationReconcileDifferencePageReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationReconcileDifferencePageRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationReconcileReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationReconcileRespDto;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.dao.WmsMigrationIssueMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.entity.WmsMigrationIssue;
import com.huake.erp.wms.migration.model.MigrationReconcileResponse;
import com.huake.erp.wms.vo.req.WmsMigrationReconcileDiffPageReqVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * ERP 对账受理、WMS 差异分页和本地差异证据落库服务。
 */
@Service
public class MigrationReconcileOrchestrationService {

    private static final int ISSUE_SOURCE_WMS = 1;
    private static final int ISSUE_SEVERITY_BLOCKING = 2;
    private static final int ISSUE_STATUS_OPEN = 0;

    @Resource
    private WmsMigrationBatchMapper batchMapper;

    @Resource
    private WmsMigrationIssueMapper issueMapper;

    @Resource
    private MigrationWmsGateway wmsGateway;

    @Resource
    private MigrationDigestService digestService;

    /**
     * 从 ERP 批次快照构造对账请求，调用 WMS 并保存请求摘要。
     *
     * @param batchId ERP 批次 ID
     * @return 对账受理响应
     */
    public MigrationReconcileResponse reconcile(Long batchId) {
        WmsMigrationBatch batch = requireBatch(batchId);
        if (batch.getCostResultDigest() == null || batch.getSourceManifestDigest() == null
                || batch.getWmsMigrationBatchId() == null) {
            throw new IllegalStateException("RECONCILE_PRECONDITION_FAILED:" + batchId);
        }
        MigrationReconcileReqDto request = new MigrationReconcileReqDto();
        request.setOperationId(digestService.stableOperationId("MIGRECON", Map.of(batchId,
                batch.getCostResultDigest())));
        request.setMigrationBatchId(batch.getWmsMigrationBatchId());
        request.setOrgId(batch.getOrgId());
        request.setSourceManifestDigest(batch.getSourceManifestDigest());
        request.setCostResultDigest(batch.getCostResultDigest());
        request.setOperatorId(batch.getOperatorId());
        request.setReviewerId(batch.getReviewerId());
        request.setTicketNo(batch.getTicketNo());
        request.setReasonRemark(batch.getReasonRemark() == null ? "历史库存迁移验收对账" : batch.getReasonRemark());
        request.setRequestDigest(digestService.digestRequest(request, "requestDigest"));
        batch.setReconcileOperationId(request.getOperationId());
        batch.setReconcileRequestDigest(request.getRequestDigest());
        batch.setReconcileRequestPayload(digestService.canonicalize(request));
        batchMapper.updateById(batch);
        MigrationReconcileRespDto remote = wmsGateway.reconcile(request);
        validateResponse(batch, request, remote);
        batch.setCheckpoint("RECONCILE_ACCEPTED");
        batch.setCheckpointPayload(JSON.toJSONString(remote));
        batch.setUpdateTime(LocalDateTime.now());
        batch.setUpdateBy(batch.getOperatorId());
        batchMapper.updateById(batch);
        MigrationReconcileResponse response = new MigrationReconcileResponse();
        response.setRemote(remote);
        response.setPersistedAt(LocalDateTime.now());
        response.setPersistedDifferenceCount(remote.getDifferenceCount());
        return response;
    }

    /**
     * 查询 WMS 差异并将每页差异按稳定键幂等落到 ERP 问题表。
     *
     * <p>仅凭 ERP 批次 ID 定位：对账任务 ID 从批次受理报文（checkpoint_payload）解析，
     * WMS 批次 ID 与管控身份取自批次数据，前端无需感知。</p>
     *
     * @param request 差异分页查询入参
     * @return WMS 差异分页
     */
    public Page<MigrationReconcileDifferencePageRespDto> pageDifferences(
            WmsMigrationReconcileDiffPageReqVo request) {
        WmsMigrationBatch batch = requireBatch(request.getBatchId());
        MigrationReconcileDifferencePageReqDto remoteRequest = new MigrationReconcileDifferencePageReqDto();
        remoteRequest.setMigrationBatchId(batch.getWmsMigrationBatchId());
        remoteRequest.setOrgId(batch.getOrgId());
        remoteRequest.setReconciliationTaskId(requireLatestTaskId(batch));
        remoteRequest.setReconcileKey(request.getReconcileKey());
        remoteRequest.setDifferenceType(request.getDifferenceType());
        remoteRequest.setPageNum(request.getPageNum());
        remoteRequest.setPageSize(request.getPageSize());
        Page<MigrationReconcileDifferencePageRespDto> page =
                wmsGateway.pageReconciliationDifferences(remoteRequest);
        List<MigrationReconcileDifferencePageRespDto> records = page.getRecords();
        if (records != null) {
            records.forEach(item -> persistDifference(batch, item));
        }
        return page;
    }

    /**
     * 从批次检查点受理报文解析最近一轮对账任务 ID。
     *
     * @param batch ERP 迁移批次
     * @return 对账任务 ID
     */
    private Long requireLatestTaskId(WmsMigrationBatch batch) {
        if (!"RECONCILE_ACCEPTED".equals(batch.getCheckpoint()) || batch.getCheckpointPayload() == null) {
            throw new ServiceException(new ErrorCodeModel(400, "迁移批次尚未受理对账，无法查询差异"));
        }
        Object taskId = JSON.parseObject(batch.getCheckpointPayload()).get("reconciliationTaskId");
        if (taskId == null) {
            throw new ServiceException(new ErrorCodeModel(400, "迁移批次对账受理报文缺少任务 ID"));
        }
        return Long.valueOf(taskId.toString());
    }

    private WmsMigrationBatch requireBatch(Long batchId) {
        WmsMigrationBatch batch = batchMapper.selectOne(Wrappers.<WmsMigrationBatch>lambdaQuery()
                .eq(WmsMigrationBatch::getId, batchId)
                .eq(WmsMigrationBatch::getDeleteFlag, 0));
        if (batch == null) {
            throw new ServiceException(new ErrorCodeModel(400, "迁移批次不存在:" + batchId));
        }
        return batch;
    }

    private void persistDifference(WmsMigrationBatch batch,
                                   MigrationReconcileDifferencePageRespDto difference) {
        // 问题身份只绑定批次和差异稳定键，不绑定对账任务：重新验收生成新任务后，同一来源差异不会重复落库。
        String issueKey = digestService.digest(Map.of("batchId", batch.getId(),
                "reconcileKey", difference.getReconcileKey()));
        WmsMigrationIssue existing = issueMapper.selectOne(Wrappers.<WmsMigrationIssue>lambdaQuery()
                .eq(WmsMigrationIssue::getTenantId, batch.getTenantId())
                .eq(WmsMigrationIssue::getOrgId, batch.getOrgId())
                .eq(WmsMigrationIssue::getMigrationBatchId, batch.getId())
                .eq(WmsMigrationIssue::getIssueKeyDigest, issueKey));
        if (existing != null) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        WmsMigrationIssue issue = new WmsMigrationIssue();
        issue.setMigrationBatchId(batch.getId());
        issue.setStageCode("RECONCILE");
        issue.setIssueCode(difference.getReasonCode() == null ? difference.getDifferenceType()
                : difference.getReasonCode());
        issue.setIssueSource(ISSUE_SOURCE_WMS);
        issue.setSeverity(ISSUE_SEVERITY_BLOCKING);
        issue.setIssueStatus(ISSUE_STATUS_OPEN);
        issue.setIssueKeyDigest(issueKey);
        issue.setSourceTable(difference.getSourceTable());
        issue.setSourceRecordId(parseLong(difference.getSourcePrimaryKey()));
        issue.setIssueMessage("WMS迁移对账差异: " + difference.getDifferenceType());
        issue.setEvidencePayload(difference.getEvidencePayload());
        issue.setEvidenceDigest(digestService.digestPayload(difference.getEvidencePayload() == null ? "{}"
                : difference.getEvidencePayload()));
        issue.setVersion(0L);
        issue.setDeleteFlag(0);
        issue.setCreateTime(now);
        issue.setUpdateTime(now);
        issue.setCreateBy(batch.getOperatorId());
        issue.setUpdateBy(batch.getOperatorId());
        issue.setOrgId(batch.getOrgId());
        issue.setTenantId(batch.getTenantId());
        issueMapper.insert(issue);
    }

    private Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    /**
     * 校验 WMS 对账受理响应，避免空响应或跨批次响应污染 ERP 检查点。
     *
     * @param batch    ERP 迁移批次
     * @param request  本次对账请求
     * @param response WMS 对账响应
     */
    private void validateResponse(WmsMigrationBatch batch, MigrationReconcileReqDto request,
                                  MigrationReconcileRespDto response) {
        if (response == null || !JHLongUtil.isNotNullOrZero(response.getMigrationBatchId())
                || !JHLongUtil.isNotNullOrZero(response.getReconciliationTaskId())
                || response.getStatus() == null || response.getDifferenceCount() == null
                || response.getBlockingDifferenceCount() == null || response.getAcceptedAt() == null
                || response.getSourceDigest() == null || response.getSourceDigest().isBlank()
                || response.getCostResultDigest() == null || response.getCostResultDigest().isBlank()) {
            throw new IllegalStateException("RECONCILE_RESPONSE_INCOMPLETE:" + batch.getId());
        }
        if (!Objects.equals(batch.getWmsMigrationBatchId(), response.getMigrationBatchId())
                || !request.getSourceManifestDigest().equalsIgnoreCase(response.getSourceDigest())
                || !request.getCostResultDigest().equalsIgnoreCase(response.getCostResultDigest())
                || response.getDifferenceCount() < 0 || response.getBlockingDifferenceCount() < 0
                || response.getBlockingDifferenceCount() > response.getDifferenceCount()) {
            throw new IllegalStateException("RECONCILE_RESPONSE_CONFLICT:" + batch.getId());
        }
    }
}

