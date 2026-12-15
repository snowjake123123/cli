package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.wms.api.dto.migration.MigrationCostFactFragmentQueryReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostFactFragmentRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostFactScopeQueryReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostFactScopeRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultFragmentAcceptReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultFragmentAcceptRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultSealReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultSealRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationDiscardRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationExecuteReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationExecuteRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationIssuePageReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationIssuePageRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationPrecheckReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationPrecheckRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationReconcileDifferencePageReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationReconcileDifferencePageRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationReconcileReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationReconcileRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationScopeDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceFragmentAcceptReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceFragmentAcceptRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceSealReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceSealRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationStageManifestDto;
import com.huake.erp.wms.api.dto.migration.MigrationStatusReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationStatusRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationTableWatermarkDto;
import com.huake.erp.wms.migration.client.MigrationWmsClient;
import com.huake.erp.wms.migration.dao.MigrationMasterDataMapper;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.entity.WmsMigrationSourceFragment;
import com.huake.erp.wms.migration.model.MigrationScopeRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 历史迁移 WMS 控制面远程网关。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Service
public class MigrationWmsGateway {

    @Resource
    private MigrationWmsClient migrationWmsClient;

    @Resource
    private MigrationDigestService migrationDigestService;

    @Resource
    private WmsMigrationBatchMapper migrationBatchMapper;

    @Resource
    private MigrationMasterDataMapper migrationMasterDataMapper;

    /**
     * 向 WMS 发送预检查请求，并返回幂等批次身份。
     *
     * @param batch ERP 本地迁移批次
     * @return WMS 预检查响应
     */
    public MigrationPrecheckRespDto precheck(WmsMigrationBatch batch) {
        log.info("开始WMS迁移预检查，erpBatchId={}，operationId={}", batch.getId(), batch.getPrecheckOperationId());
        // 1. 首次固化报文；已有请求只核验并复用，不重新扫描来源范围。
        MigrationPrecheckReqDto request;
        if (batch.getPrecheckRequestPayload() != null && !batch.getPrecheckRequestPayload().isBlank()) {
            // 结果未知时复用第一次固化的范围和摘要，不以当前组织清单重解释原操作号。
            request = JSON.parseObject(batch.getPrecheckRequestPayload(), MigrationPrecheckReqDto.class);
            if (request == null || batch.getPrecheckOperationId() == null || batch.getPrecheckRequestDigest() == null
                    || !batch.getPrecheckOperationId().equals(request.getOperationId())
                    || !batch.getPrecheckRequestDigest().equals(request.getPrecheckRequestDigest())
                    || !batch.getPrecheckRequestDigest().equals(
                    migrationDigestService.digestRequest(request, "precheckRequestDigest"))) {
                throw new ServiceException(new ErrorCodeModel(400, "本地迁移预检查原始请求校验失败"));
            }
        } else {
            request = buildPrecheckRequest(batch);
            batch.setPrecheckRequestDigest(request.getPrecheckRequestDigest());
            batch.setPrecheckRequestPayload(migrationDigestService.canonicalize(request));
            migrationBatchMapper.updateById(batch);
        }
        // 2. 以原操作号发送，远程响应异常交给调用方保留结果未知状态。
        BaseResult<MigrationPrecheckRespDto> result = migrationWmsClient.precheck(request);
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw new ServiceException(new ErrorCodeModel(result == null ? 500 : result.getCode(),
                    result == null ? "WMS迁移预检查响应为空" : result.getMsg()));
        }
        log.info("WMS迁移预检查完成，erpBatchId={}，wmsBatchId={}，operationId={}",
                batch.getId(), result.getData().getMigrationBatchId(), batch.getPrecheckOperationId());
        return result.getData();
    }

    /**
     * 首次发送前建立不可变预检查请求，后续重试只读取已固化报文。
     *
     * @param batch ERP 本地迁移批次
     * @return 首次预检查请求
     */
    private MigrationPrecheckReqDto buildPrecheckRequest(WmsMigrationBatch batch) {
        MigrationPrecheckReqDto request = new MigrationPrecheckReqDto();
        request.setOperationId(batch.getPrecheckOperationId());
        request.setMigrationType(batch.getMigrationType());
        request.setOrgId(batch.getOrgId());
        request.setReleaseId(batch.getReleaseId());
        request.setCutoverId(batch.getCutoverId());
        request.setSourceCutoffTime(batch.getSourceCutoffAt());
        request.setSourceSnapshotRef(batch.getSourceSnapshotRef());
        request.setSourceSchemaVersion(batch.getSourceSchemaVersion());
        request.setInitializationNo(batch.getInitializationNo());
        request.setLegacyBatchInitializationDigest(batch.getLegacyBatchInitializationDigest());
        request.setOperatorId(batch.getOperatorId());
        request.setReviewerId(batch.getReviewerId());
        request.setTicketNo(batch.getTicketNo());
        request.setReasonRemark(batch.getReasonRemark());
        List<MigrationScopeDto> scopes = migrationMasterDataMapper.selectMigrationScopes().stream()
                .map(this::toScopeDto).toList();
        if (scopes.isEmpty()) {
            throw new ServiceException(new ErrorCodeModel(400, "历史迁移来源未解析出任何租户组织范围"));
        }
        request.setScopes(scopes);
        request.setPrecheckRequestDigest(migrationDigestService.digestRequest(request,
                "precheckRequestDigest"));
        return request;
    }

    private MigrationScopeDto toScopeDto(MigrationScopeRecord source) {
        MigrationScopeDto target = new MigrationScopeDto();
        target.setTenantId(source.getTenantId());
        target.setOrgId(source.getOrgId());
        return target;
    }

    /**
     * 发送已固化的来源分片；请求重试只复用本地分片原始载荷。
     *
     * @param fragment 本地来源分片
     * @param batch    ERP 迁移批次
     * @return WMS 接收结果
     */
    public MigrationSourceFragmentAcceptRespDto acceptSourceFragment(
            WmsMigrationSourceFragment fragment, WmsMigrationBatch batch) {
        MigrationSourceFragmentAcceptReqDto request = JSON.parseObject(fragment.getRequestPayload(),
                MigrationSourceFragmentAcceptReqDto.class);
        if (request == null || !fragment.getOperationId().equals(request.getOperationId())) {
            throw new ServiceException(new ErrorCodeModel(400, "本地来源分片原始请求缺失"));
        }
        BaseResult<MigrationSourceFragmentAcceptRespDto> result = migrationWmsClient.acceptSourceFragment(request);
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw new ServiceException(new ErrorCodeModel(result == null ? 500 : result.getCode(),
                    result == null ? "WMS来源分片接收响应为空" : result.getMsg()));
        }
        return result.getData();
    }

    /**
     * 构造来源分片接收请求。用于首次准备摘要和后续发送复用同一请求字段。
     *
     * @param fragment 本地来源分片
     * @param batch    ERP迁移批次
     * @return 来源分片请求
     */
    public MigrationSourceFragmentAcceptReqDto buildSourceFragmentRequest(
            WmsMigrationSourceFragment fragment, WmsMigrationBatch batch) {
        MigrationSourceFragmentAcceptReqDto request = new MigrationSourceFragmentAcceptReqDto();
        request.setOperationId(fragment.getOperationId());
        request.setRequestDigest(fragment.getRequestDigest());
        request.setMigrationBatchId(batch.getWmsMigrationBatchId());
        request.setScopeId(fragment.getScopeId());
        request.setMigrationBatchNo(batch.getMigrationBatchNo());
        request.setOrgId(fragment.getOrgId());
        request.setSourceSchemaVersion(fragment.getSourceSchemaVersion());
        request.setRuleVersion(fragment.getRuleVersion());
        request.setStageCode(fragment.getStageCode());
        request.setFragmentNo(fragment.getFragmentNo());
        request.setFinalFragmentFlag(fragment.getFinalFragmentFlag() == 1);
        request.setSourceCutoffTime(fragment.getSourceCutoffAt());
        request.setSourceCursorStart(fragment.getSourceCursorStart());
        request.setSourceCursorEnd(fragment.getSourceCursorEnd());
        request.setRecordCount(fragment.getRecordCount());
        request.setChildRecordCount(fragment.getChildRecordCount());
        request.setQuantityDigest(fragment.getQuantityDigest());
        request.setStageDigest(fragment.getStageDigest());
        request.setPayloadDigest(fragment.getPayloadDigest());
        request.setPayload(fragment.getPayload());
        return request;
    }

    /**
     * 封存 ERP 已生成的来源清单。
     *
     * @param batch                ERP 迁移批次
     * @param fragmentCount        分片数量
     * @param sourceManifestDigest 来源清单摘要
     * @param tableWatermarks      来源表水位
     * @param stageManifests       来源阶段清单
     * @return WMS 封存结果
     */
    public MigrationSourceSealRespDto sealSources(WmsMigrationBatch batch, int fragmentCount,
                                                  String sourceManifestDigest,
                                                  List<MigrationTableWatermarkDto> tableWatermarks,
                                                  List<MigrationStageManifestDto> stageManifests) {
        MigrationSourceSealReqDto request = new MigrationSourceSealReqDto();
        request.setOperationId(batch.getSourceSealOperationId());
        request.setMigrationBatchId(batch.getWmsMigrationBatchId());
        request.setMigrationBatchNo(batch.getMigrationBatchNo());
        request.setOrgId(batch.getOrgId());
        request.setSourceSchemaVersion(batch.getSourceSchemaVersion());
        request.setRuleVersion(batch.getRuleVersion());
        request.setSourceCutoffTime(batch.getSourceCutoffAt());
        request.setSourceFragmentCount(fragmentCount);
        request.setSourceManifestDigest(sourceManifestDigest);
        request.setTableWatermarks(tableWatermarks);
        request.setStageManifests(stageManifests);
        request.setRequestDigest(migrationDigestService.digestRequest(request, "requestDigest"));
        String payload = migrationDigestService.canonicalize(request);
        batch.setSourceSealRequestDigest(request.getRequestDigest());
        batch.setSourceSealRequestPayload(payload);
        migrationBatchMapper.updateById(batch);
        BaseResult<MigrationSourceSealRespDto> result = migrationWmsClient.sealSources(request);
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw new ServiceException(new ErrorCodeModel(result == null ? 500 : result.getCode(),
                    result == null ? "WMS来源封存响应为空" : result.getMsg()));
        }
        return result.getData();
    }

    /**
     * 调用 WMS 受理历史库存后台回放。
     *
     * @param request 已固化原始执行请求
     * @return 执行受理结果
     */
    public MigrationExecuteRespDto execute(MigrationExecuteReqDto request) {
        BaseResult<MigrationExecuteRespDto> result = migrationWmsClient.execute(request);
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw new ServiceException(new ErrorCodeModel(result == null ? 500 : result.getCode(),
                    result == null ? "WMS迁移执行响应为空" : result.getMsg()));
        }
        return result.getData();
    }

    /**
     * 查询 WMS 迁移状态。查询失败直接抛出，让上层保留原操作号并进入结果未知恢复。
     *
     * @param request 状态查询请求
     * @return WMS 状态
     */
    public MigrationStatusRespDto status(MigrationStatusReqDto request) {
        BaseResult<MigrationStatusRespDto> result = migrationWmsClient.status(request);
        return requireData(result, "WMS迁移状态响应为空");
    }

    /**
     * 分页读取 WMS 迁移问题。
     *
     * @param request 问题分页请求
     * @return WMS 问题分页
     */
    public Page<MigrationIssuePageRespDto> pageIssues(MigrationIssuePageReqDto request) {
        BaseResult<Page<MigrationIssuePageRespDto>> result = migrationWmsClient.pageIssues(request);
        return requireData(result, "WMS迁移问题分页响应为空");
    }

    /**
     * 受理 WMS 迁移对账任务。
     *
     * @param request 对账请求
     * @return 对账受理结果
     */
    public MigrationReconcileRespDto reconcile(MigrationReconcileReqDto request) {
        BaseResult<MigrationReconcileRespDto> result = migrationWmsClient.reconcile(request);
        return requireData(result, "WMS迁移对账响应为空");
    }

    /**
     * 分页读取 WMS 对账差异。
     *
     * @param request 差异分页请求
     * @return 对账差异分页
     */
    public Page<MigrationReconcileDifferencePageRespDto> pageReconciliationDifferences(
            MigrationReconcileDifferencePageReqDto request) {
        BaseResult<Page<MigrationReconcileDifferencePageRespDto>> result =
                migrationWmsClient.pageReconciliationDifferences(request);
        return requireData(result, "WMS迁移对账差异响应为空");
    }

    /**
     * 查询固定编号的 WMS 成本事实分片。
     *
     * @param request 成本事实分片请求
     * @return 成本事实分片
     */
    public MigrationCostFactFragmentRespDto queryCostFactFragment(MigrationCostFactFragmentQueryReqDto request) {
        BaseResult<MigrationCostFactFragmentRespDto> result = migrationWmsClient.queryCostFactFragment(request);
        return requireData(result, "WMS成本事实分片响应为空");
    }

    /**
     * 查询批次已冻结成本事实的 scope 拉取清单。
     *
     * @param request scope 清单查询请求
     * @return scope 汇总清单
     */
    public List<MigrationCostFactScopeRespDto> queryCostFactScopes(MigrationCostFactScopeQueryReqDto request) {
        BaseResult<List<MigrationCostFactScopeRespDto>> result =
                migrationWmsClient.queryCostFactScopes(request);
        return requireData(result, "WMS成本事实scope清单响应为空");
    }

    /**
     * 接收 ERP 成本结果分片。
     *
     * @param request 成本结果分片请求
     * @return 成本结果分片响应
     */
    public MigrationCostResultFragmentAcceptRespDto acceptCostResultFragment(
            MigrationCostResultFragmentAcceptReqDto request) {
        BaseResult<MigrationCostResultFragmentAcceptRespDto> result =
                migrationWmsClient.acceptCostResultFragment(request);
        return requireData(result, "WMS成本结果分片响应为空");
    }

    /**
     * 封存 ERP 成本结果。
     *
     * @param request 成本结果封存请求
     * @return 成本结果封存响应
     */
    public MigrationCostResultSealRespDto sealCostResults(MigrationCostResultSealReqDto request) {
        BaseResult<MigrationCostResultSealRespDto> result = migrationWmsClient.sealCostResults(request);
        return requireData(result, "WMS成本结果封存响应为空");
    }

    /**
     * 全量物理废弃 WMS 侧全部迁移批次（无入参，不论状态）。
     *
     * @return 各批次废弃响应
     */
    public java.util.List<MigrationDiscardRespDto> discardAll() {
        BaseResult<java.util.List<MigrationDiscardRespDto>> result = migrationWmsClient.discardAll();
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw new ServiceException(new ErrorCodeModel(result == null ? 500 : result.getCode(),
                    result == null ? "WMS迁移废弃响应为空" : result.getMsg()));
        }
        return result.getData();
    }

    private <T> T requireData(BaseResult<T> result, String emptyMessage) {
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw new ServiceException(new ErrorCodeModel(result == null ? 500 : result.getCode(),
                    result == null ? emptyMessage : result.getMsg()));
        }
        return result.getData();
    }
}

