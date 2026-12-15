package com.huake.erp.wms.service.dispatch;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.system.service.WmsMasterDataDispatchPort;
import com.huake.erp.wms.api.dto.PositionBatchDeleteReqDto;
import com.huake.erp.wms.api.dto.PositionBatchStatusSyncReqDto;
import com.huake.erp.wms.api.dto.PositionBatchSyncReqDto;
import com.huake.erp.wms.api.dto.WarehouseBatchDeleteReqDto;
import com.huake.erp.wms.api.dto.WarehouseBatchStatusSyncReqDto;
import com.huake.erp.wms.api.dto.WarehouseBatchSyncReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaCompensationPolicyEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.saga.SagaExecutor;
import com.huake.erp.saga.SagaRegisterCommand;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaStepCommand;
import com.huake.erp.saga.SagaTransactionSupport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 主数据可靠派发端口适配器：把仓库、仓位主数据同步请求登记为派发组并注册提交后执行。
 *
 * <p>实现 system-service 定义的端口接口（单体应用同上下文按类型注入）。主数据修改
 * 事件彼此独立，无跨事件互斥需求，rootBusinessId 取事件唯一 ID 使并发门禁按事件隔离，
 * 避免上一次同步未完成时阻塞下一次仓库或仓位维护操作；WMS 侧按 sourceVersion 比较
 * 天然保序。主数据同步无 ERP 回写，完成处理器为共享空实现。</p>
 *
 * @author 杨海生
 * @since 2026-08-19
 */
@Slf4j
@Service
public class WmsMasterDataDispatchAdapterService implements WmsMasterDataDispatchPort {

    @Resource
    private SagaCoordinatorService sagaService;

    @Resource
    private SagaExecutor dispatchExecutor;

    @Override
    public void dispatchPositionReplacement(WarehouseOperationReqDto<PositionBatchDeleteReqDto> deleteRequest,
                                             WarehouseOperationReqDto<PositionBatchSyncReqDto> syncRequest) {
        List<Long> ids = syncRequest.getData().getPositionItems().stream().map(item -> item.getPositionId()).toList();
        registerMasterData(SagaBusinessEventTypeEnum.POSITION_SYNC, WmsActionTypeEnum.POSITION_SYNC,
                syncRequest, ids, null, remoteStep(WmsActionTypeEnum.POSITION_DELETE_SYNC, deleteRequest, 1));
    }

    @Override
    public void dispatchWarehouseSync(WarehouseOperationReqDto<WarehouseBatchSyncReqDto> request) {
        List<Long> warehouseIds = request.getData().getWarehouseItems().stream()
                .map(item -> item.getWarehouseId()).toList();
        registerMasterData(SagaBusinessEventTypeEnum.WAREHOUSE_SYNC, WmsActionTypeEnum.WAREHOUSE_SYNC,
                request, warehouseIds, firstWarehouseCode(request));
    }

    @Override
    public void dispatchWarehouseStatus(WarehouseOperationReqDto<WarehouseBatchStatusSyncReqDto> request) {
        List<Long> warehouseIds = request.getData().getWarehouseItems().stream()
                .map(item -> item.getWarehouseId()).toList();
        registerMasterData(SagaBusinessEventTypeEnum.WAREHOUSE_STATUS, WmsActionTypeEnum.WAREHOUSE_STATUS_SYNC,
                request, warehouseIds, null);
    }

    @Override
    public void dispatchWarehouseDelete(WarehouseOperationReqDto<WarehouseBatchDeleteReqDto> request) {
        List<Long> warehouseIds = request.getData().getWarehouseItems().stream()
                .map(item -> item.getWarehouseId()).toList();
        registerMasterData(SagaBusinessEventTypeEnum.WAREHOUSE_DELETE, WmsActionTypeEnum.WAREHOUSE_DELETE_SYNC,
                request, warehouseIds, null);
    }

    @Override
    public void dispatchPositionSync(WarehouseOperationReqDto<PositionBatchSyncReqDto> request) {
        List<Long> positionIds = request.getData().getPositionItems().stream()
                .map(item -> item.getPositionId()).toList();
        registerMasterData(SagaBusinessEventTypeEnum.POSITION_SYNC, WmsActionTypeEnum.POSITION_SYNC,
                request, positionIds, null);
    }

    @Override
    public void dispatchPositionStatus(WarehouseOperationReqDto<PositionBatchStatusSyncReqDto> request) {
        List<Long> positionIds = request.getData().getPositionItems().stream()
                .map(item -> item.getPositionId()).toList();
        registerMasterData(SagaBusinessEventTypeEnum.POSITION_STATUS, WmsActionTypeEnum.POSITION_STATUS_SYNC,
                request, positionIds, null);
    }

    @Override
    public void dispatchPositionDelete(WarehouseOperationReqDto<PositionBatchDeleteReqDto> request) {
        List<Long> positionIds = request.getData().getPositionItems().stream()
                .map(item -> item.getPositionId()).toList();
        registerMasterData(SagaBusinessEventTypeEnum.POSITION_DELETE, WmsActionTypeEnum.POSITION_DELETE_SYNC,
                request, positionIds, null);
    }

    /**
     * 按主数据事件登记派发组：报文在调用方事务内一次冻结，整批作为单条明细原样重放。
     *
     * @param eventType 业务事件类型
     * @param action 派发动作
     * @param request 已组装的 WMS 请求信封
     * @param entityIds 本次同步的仓库或仓位 ID 集合
     * @param businessCode 首个实体编码快照，无编码语义时为空
     */
    private void registerMasterData(SagaBusinessEventTypeEnum eventType, WmsActionTypeEnum action,
                                    WarehouseOperationReqDto<?> request, List<Long> entityIds,
                                    String businessCode) {
        registerMasterData(eventType, action, request, entityIds, businessCode, null);
    }

    /**
     * 带前置删除步骤的登记也在原业务事务内完成，异步完成顺序由步骤依赖保证。
     */
    private void registerMasterData(SagaBusinessEventTypeEnum eventType, WmsActionTypeEnum action,
                                    WarehouseOperationReqDto<?> request, List<Long> entityIds,
                                    String businessCode, SagaStepCommand preceding) {
        String auditJson = buildAuditJson(entityIds);
        int remoteNo = preceding == null ? 1 : 2;
        SagaStepCommand remoteStep = remoteStep(action, request, remoteNo);
        remoteStep.setDependsOnStepNo(preceding == null ? null : 1);

        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(eventType.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.ORG_WAREHOUSE.getValue());
        command.setBusinessId(entityIds.isEmpty() ? 0L : entityIds.get(0));
        // 主数据事件彼此独立，门禁键按事件唯一，避免上一次同步未完成阻塞下一次维护操作
        command.setRootBusinessId(IdWorker.getId());
        command.setBusinessCode(businessCode);
        command.setOldStateJson(auditJson);
        SagaStepCommand completionStep = new SagaStepCommand();
        completionStep.setStepNo(remoteNo + 1);
        completionStep.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        completionStep.setDependsOnStepNo(remoteNo);
        completionStep.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        completionStep.setHandlerKey(MasterDataDispatchCompletionService.HANDLER_KEY);
        completionStep.setHandlerPayload(auditJson);
        command.setSteps(preceding == null ? List.of(remoteStep, completionStep)
                : List.of(preceding, remoteStep, completionStep));

        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("主数据同步 Saga 已登记，sagaId={}，eventType={}，entityIds={}，operationId={}",
                saga.getId(), eventType.getEventType(), entityIds, request.getOperationId());
    }

    /**
     * 组装不可变远程步骤，重试仍使用登记时冻结的操作号与报文。
     */
    private SagaStepCommand remoteStep(WmsActionTypeEnum action, WarehouseOperationReqDto<?> request, int number) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(number);
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        step.setFactLevel(SagaFactLevelEnum.REMOTE_SYNC.getValue());
        step.setExecutorKey(WmsSagaRouteEnum.ACTION.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setActionType(action.getActionType());
        step.setRequest(request);
        return step;
    }

    /**
     * 组装受影响实体 ID 审计 JSON，同时作为完成上下文与事件状态快照。
     */
    private String buildAuditJson(List<Long> entityIds) {
        Map<String, Object> audit = new HashMap<>(2);
        audit.put("entityIds", new ArrayList<>(entityIds));
        return JSON.toJSONString(audit);
    }

    /**
     * 取首个仓库编码作为单据编号快照，便于人工排查定位。
     */
    private String firstWarehouseCode(WarehouseOperationReqDto<WarehouseBatchSyncReqDto> request) {
        return request.getData().getWarehouseItems().isEmpty()
                ? null : request.getData().getWarehouseItems().get(0).getWarehouseCode();
    }
}
