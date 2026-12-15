package com.huake.erp.wms.service;

import cn.hutool.crypto.digest.DigestUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysWarehousePosition;
import com.huake.erp.product.service.wms.InventorySkuSnapshotAssembler;
import com.huake.erp.saga.SagaAdminRetryResult;
import com.huake.erp.saga.SagaRecoveryService;
import com.huake.erp.saga.dao.SagaInstanceMapper;
import com.huake.erp.saga.dao.SagaStepMapper;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.dao.SysWarehousePositionMapper;
import com.huake.erp.system.service.WmsWarehousePositionSyncService;
import com.huake.erp.wms.api.dto.MasterDataRecoveryReqDto;
import com.huake.erp.wms.api.dto.PositionBatchDeleteReqDto;
import com.huake.erp.wms.api.dto.PositionBatchSyncReqDto;
import com.huake.erp.wms.api.dto.SkuBatchSyncItemDto;
import com.huake.erp.wms.api.dto.SkuBatchSyncReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.api.feign.RemoteWmsSkuService;
import com.huake.erp.wms.api.feign.RemoteWmsWarehouseService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

/**
 * 原主数据Saga受控恢复；保持Token及当前租户组织范围，不校验必须为原制单人。
 *
 * @author kimi0614
 * @since 2026-10-21
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MasterDataSagaRecoveryService {

    private final SagaInstanceMapper instanceMapper;
    private final SagaStepMapper stepMapper;
    private final InventorySkuSnapshotAssembler skuAssembler;
    private final RemoteWmsSkuService skuService;
    private final RemoteWmsWarehouseService warehouseService;
    private final WmsWarehousePositionSyncService positionSyncService;
    private final SysWarehousePositionMapper positionMapper;
    private final SagaRecoveryService sagaRecoveryService;

    /**
     * 按最新ERP档案及WMS历史成功证明收敛无来源版本的原SKU事件。
     *
     * @param sagaId 原SKU修改Saga
     * @return 原Saga正常推进后的状态
     */
    public SagaAdminRetryResult recoverSku(Long sagaId) {
        log.info("开始核验旧SKU原Saga恢复，sagaId={}", sagaId);
        // 1. 读取原冻结步骤及ERP当前档案，不接受客户端提供替代业务内容。
        SagaStep step = load(sagaId, "SKU_MODIFY", 22, false);
        WarehouseOperationReqDto<SkuBatchSyncReqDto> original = parse(step, SkuBatchSyncReqDto.class);
        List<Long> ids = original.getData().getSkuItems().stream().map(SkuBatchSyncItemDto::getSkuPdId).toList();
        MasterDataRecoveryReqDto recovery = recovery(step);
        recovery.setCurrentSkuItems(skuAssembler.assemble(step.getOrgId(), ids).stream().map(snapshot -> {
            SkuBatchSyncItemDto item = new SkuBatchSyncItemDto();
            BeanUtils.copyProperties(snapshot, item);
            item.setLineKey(String.valueOf(snapshot.getSkuPdId()));
            return item;
        }).toList());
        // 2. 提供已成功步骤原文；WMS还需交叉核验其持久摘要和逐行成功回执。
        List<SagaStep> proofs = stepMapper.selectSucceededSkuProofs(step.getOrgId(), ids);
        if (proofs.stream().anyMatch(proof -> !Objects.equals(proof.getTenantId(), step.getTenantId())
                || !Objects.equals(proof.getRequestDigest(), DigestUtil.sha256Hex(proof.getRequestPayload())))) {
            throw conflict();
        }
        recovery.setSuccessfulRequestPayloads(proofs.stream().map(SagaStep::getRequestPayload).toList());
        requireSuccess(skuService.recoverLegacySku(recovery));
        log.info("旧SKU原号已完成WMS证明核验，推进原Saga，sagaId={}，operationId={}", sagaId, step.getOperationId());
        return sagaRecoveryService.retryNow(sagaId, true);
    }

    /**
     * 核对原仓位ID仍有效后准备WMS人工记录，再按原号重试原Saga。
     *
     * @param sagaId 原仓位新增Saga
     * @return 原Saga正常推进后的状态
     */
    public SagaAdminRetryResult recoverPosition(Long sagaId) {
        log.info("开始核验原仓位同步恢复，sagaId={}", sagaId);
        SagaStep step = load(sagaId, "POSITION_SYNC", 27, false);
        WarehouseOperationReqDto<PositionBatchSyncReqDto> original = parse(step, PositionBatchSyncReqDto.class);
        positionSyncService.assertCurrentPositions(original.getData().getPositionItems());
        requireSuccess(warehouseService.preparePositionRecovery(recovery(step)));
        log.info("原仓位同步已允许重试，sagaId={}，operationId={}", sagaId, step.getOperationId());
        return sagaRecoveryService.retryNow(sagaId, true);
    }

    /**
     * 原成功删除Saga对应ERP旧ID已不存在时，校正WMS漏写的删除标志。
     *
     * @param sagaId 原已完成删除Saga
     * @return 校正结果
     */
    public boolean repairPositionDeletion(Long sagaId) {
        log.info("开始核验原成功仓位删除校正，sagaId={}", sagaId);
        SagaStep step = load(sagaId, "POSITION_DELETE", 104, true);
        WarehouseOperationReqDto<PositionBatchDeleteReqDto> original = parse(step, PositionBatchDeleteReqDto.class);
        List<Long> ids = original.getData().getPositionItems().stream().map(item -> item.getPositionId()).toList();
        if (ids.isEmpty() || positionMapper.selectCount(new LambdaQueryWrapper<SysWarehousePosition>()
                .in(SysWarehousePosition::getId, ids)) != 0) {
            throw conflict();
        }
        BaseResult<Boolean> result = warehouseService.repairPositionDeletion(recovery(step));
        requireSuccess(result);
        log.info("原成功仓位删除校正完成，sagaId={}，positionCount={}", sagaId, ids.size());
        return Boolean.TRUE.equals(result.getData());
    }

    /**
     * 读取当前租户、组织的原冻结步骤，拒绝活动租约、补偿和不匹配事件。
     */
    private SagaStep load(Long sagaId, String event, int action, boolean completed) {
        if (!JHLongUtil.isNotNullOrZero(sagaId)) {
            throw conflict();
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        SagaInstance saga = instanceMapper.selectById(sagaId);
        LocalDateTime now = LocalDateTime.now();
        if (saga == null || !Objects.equals(saga.getDeleteFlag(), 0)
                || !Objects.equals(saga.getOrgId(), simpleUser.getOrgId()) || !Objects.equals(saga.getTenantId(), simpleUser.getTenantId())
                || !Objects.equals(saga.getBusinessEventType(), event) || !Objects.equals(saga.getRollbackRequested(), 0)
                || (saga.getLeaseUntil() != null && saga.getLeaseUntil().isAfter(now))
                || (completed ? !Objects.equals(saga.getSagaStatus(), 3) : !List.of(0, 2, 3, 5).contains(saga.getSagaStatus()))) {
            throw conflict();
        }
        List<SagaStep> all = stepMapper.selectBySagaInstanceId(sagaId);
        List<SagaStep> remote = all.stream().filter(item -> Objects.equals(item.getStepType(), 1)).toList();
        if (remote.size() != 1 || all.stream().anyMatch(item -> !Objects.equals(item.getStepPhase(), 1)
                || !Objects.equals(item.getOrgId(), simpleUser.getOrgId()) || !Objects.equals(item.getTenantId(), simpleUser.getTenantId())
                || (item.getLeaseUntil() != null && item.getLeaseUntil().isAfter(now)))) {
            throw conflict();
        }
        SagaStep step = remote.get(0);
        if (!Objects.equals(step.getActionType(), action) || step.getRequestPayload() == null
                || !Objects.equals(step.getRequestDigest(), DigestUtil.sha256Hex(step.getRequestPayload()))) {
            throw conflict();
        }
        return step;
    }

    private <T> WarehouseOperationReqDto<T> parse(SagaStep step, Class<T> type) {
        WarehouseOperationReqDto<T> request = JSON.parseObject(step.getRequestPayload(),
                TypeReference.parametricType(WarehouseOperationReqDto.class, type));
        if (request == null || !Objects.equals(request.getOperationId(), step.getOperationId()) || !Objects.equals(request.getOrgId(), step.getOrgId())
                || (request.getTenantId() != null && !Objects.equals(request.getTenantId(), step.getTenantId())) || request.getData() == null) {
            throw conflict();
        }
        return request;
    }

    private MasterDataRecoveryReqDto recovery(SagaStep step) {
        MasterDataRecoveryReqDto recovery = new MasterDataRecoveryReqDto();
        recovery.setOriginalRequestPayload(step.getRequestPayload());
        recovery.setOriginalRequestDigest(step.getRequestDigest());
        return recovery;
    }

    private void requireSuccess(BaseResult<?> result) {
        if (result == null || !result.isSuccess()) {
            throw conflict();
        }
    }

    private ServiceException conflict() {
        return new ServiceException(CommonErrorCode.OPERATION_ERROR);
    }
}
