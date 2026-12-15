package com.huake.erp.wms.service.saga;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.saga.RemoteStepResult;
import com.huake.erp.saga.SagaParticipantAdapter;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.api.dto.*;
import com.huake.erp.wms.api.feign.RemoteWmsOperateService;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import com.huake.erp.wms.api.feign.RemoteWmsSkuService;
import com.huake.erp.wms.api.feign.RemoteWmsWarehouseService;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * WMS Saga 远程步骤调用适配器。
 *
 * <p>按动作类型把已落库报文路由到既有 WMS Feign 写接口；调用异常时使用原 operationId
 * 查询首次处理结果，WMS 已成功则回放首次结果，结果未知保持处理中交由恢复任务同 ID 重发。</p>
 *
 * @author 杨海生
 * @since 2026-08-18
 */
@Slf4j
@Service
public class WmsSagaParticipantAdapter implements SagaParticipantAdapter {

    /**
     * WMS 参与服务路由名。
     */
    @Override
    public String targetService() {
        return WmsSagaRouteEnum.TARGET_SERVICE.getValue();
    }

    /**
     * WMS 适配器只接受以 WMS. 开头的显式动作路由。
     *
     * @param routeKey 步骤路由键
     * @return 是否支持
     */
    @Override
    public boolean supportsRoute(String routeKey) {
        return WmsSagaRouteEnum.isWmsRoute(routeKey);
    }

    private static final int WMS_OPERATION_MANUAL_REVIEW_CODE = 51019;

    private static final int WMS_OPERATION_NON_RETRYABLE_FAILURE_CODE = 51060;

    /**
     * 已归档历史派生动作永久禁止重执，恢复链转人工且保留人工协议的只读核对。
     */
    private static final int WMS_OPERATION_FACT_ARCHIVED_CODE = 51074;

    private static final Set<WmsActionTypeEnum> MASTER_DATA_ACTIONS = Set.of(
            WmsActionTypeEnum.SKU_MODIFIED,
            WmsActionTypeEnum.WAREHOUSE_SYNC,
            WmsActionTypeEnum.WAREHOUSE_STATUS_SYNC,
            WmsActionTypeEnum.WAREHOUSE_DELETE_SYNC,
            WmsActionTypeEnum.POSITION_SYNC,
            WmsActionTypeEnum.POSITION_STATUS_SYNC,
            WmsActionTypeEnum.POSITION_DELETE_SYNC);

    /**
     * WMS 并发修改稳定错误码（批次日流水 CAS 冲突、库存余额乐观锁冲突等）。
     *
     * <p>此类冲突为瞬时拒绝：WMS 领域事务已回滚、未产生库存事实，且 WMS 把拒绝记录视为
     * 可恢复状态（同 operationId 重发会重新执行），必须走重试链路而非终态业务拒绝。</p>
     */
    private static final int WMS_CONCURRENT_MODIFICATION_CODE = 51006;

    /**
     * WMS 操作记录中并发修改错误的 i18n 键，用于查询恢复时识别可重发的瞬时拒绝。
     */
    private static final String WMS_CONCURRENT_MODIFICATION_I18N_KEY = "WMS_CONCURRENT_MODIFICATION";

    /**
     * WMS 盘点保护稳定错误码：目标仓库存在活动盘点保护时库存写动作被拒。
     *
     * <p>盘点是暂时状态：保护释放（盘点审批通过/终止）后同 operationId 重发即可成功
     * （WMS 把拒绝记录视为可恢复状态，REJECTED 可 CAS 转回处理中重新执行），故归 pending
     * 等待恢复任务重发，而非终态业务拒绝——否则单据永久滞留执行中。</p>
     */
    private static final int WMS_STOCKTAKE_GUARDED_CODE = 51014;

    /**
     * WMS 操作记录中盘点保护错误的 i18n 键，用于查询恢复时识别可重发的暂时拒绝。
     */
    private static final String WMS_STOCKTAKE_GUARDED_I18N_KEY = "WMS_STOCKTAKE_GUARDED";

    /**
     * 销售退货确认入库的 WMS 实收类别。
     */
    private static final int SALE_RETURN_RECEIPT_CATEGORY = 4;

    @Resource
    private RemoteWmsOperateService remoteWmsOperateService;

    @Resource
    private RemoteWmsQueryService remoteWmsQueryService;

    @Resource
    private RemoteWmsSkuService remoteWmsSkuService;

    @Resource
    private RemoteWmsWarehouseService remoteWmsWarehouseService;

    /**
     * 执行远程步骤；人工闸门开启时先查询原请求状态，避免人工态下再次调用 WMS 写接口。
     *
     * @param detail Saga 远程步骤
     * @return 结果分类载体
     */
    @Override
    public RemoteStepResult execute(SagaStep detail) {
        // 1. 先校验动作路由，未知动作不得发送远程请求。
        WmsActionTypeEnum action = WmsActionTypeEnum.of(detail.getActionType());
        if (action == null) {
            log.error("WMS Saga 动作类型未接入适配器，actionType={}，operationId={}",
                    detail.getActionType(), detail.getOperationId());
            return RemoteStepResult.rejected("WMS_SAGA_ACTION_UNSUPPORTED",
                    "Saga 动作类型未接入：" + detail.getActionType());
        }
        return withMasterDataOrgContext(detail, () -> {
            try {
                // 使用步骤内固化的 operationId、effectiveAt 和完整报文执行。
                return doExecute(action, detail);
            } catch (RuntimeException originalException) {
                // 写调用结果未知，先按原 operationId 查询首次结果，避免 WMS 已成功导致重复写库存
                log.warn("WMS Saga 写调用异常，按原 operationId 查询首次结果，operationId={}",
                        detail.getOperationId(), originalException);
                return recoverByQuery(detail, originalException);
            }
        });
    }

    /**
     * 只查询 WMS 原操作结果，不执行写接口。
     *
     * @param detail 已固化的远程步骤
     * @return 查询结果
     */
    @Override
    public RemoteStepResult query(SagaStep detail) {
        return withMasterDataOrgContext(detail,
                () -> recoverByQuery(detail, new IllegalStateException("WMS结果待确认")));
    }

    /**
     * 执行显式补偿动作。补偿步骤必须携带自己的 operationId 和完整请求，不能复用正向请求。
     *
     * @param detail 已固化的补偿步骤
     * @return 补偿结果
     */
    @Override
    public RemoteStepResult compensate(SagaStep detail) {
        WmsActionTypeEnum action = WmsActionTypeEnum.of(detail.getActionType());
        if (action == null) {
            return RemoteStepResult.rejected("SAGA_COMPENSATION_ACTION_UNSUPPORTED",
                    "补偿动作未接入：" + detail.getActionType());
        }
        try {
            return doExecute(action, detail);
        } catch (RuntimeException exception) {
            log.warn("WMS Saga 补偿调用异常，按原 operationId 查询结果，operationId={}",
                    detail.getOperationId(), exception);
            return recoverByQuery(detail, exception);
        }
    }

    /**
     * 为主数据跨组织派发临时切换认证上下文，并在调用完成后恢复原上下文。
     *
     * @param detail 固化的 Saga 远程步骤
     * @param action 在目标组织上下文中执行的远程动作
     * @return 远程动作结果
     */
    private RemoteStepResult withMasterDataOrgContext(SagaStep detail, Supplier<RemoteStepResult> action) {
        Long requestOrgId = masterDataOrgId(detail);
        if (requestOrgId == null) {
            return action.get();
        }
        Long tenantId = detail.getTenantId();
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        if (previous != null && Objects.equals(previous.getTenantId(), tenantId)
                && Objects.equals(previous.getOrgId(), requestOrgId)) {
            return action.get();
        }
        SecurityUserInfo targetUser = SecurityUserInfo.build(tenantId, requestOrgId, detail.getCreateBy());
        HuakeSecurityContextHolder.setContext(targetUser);
        try {
            // 远程调用期间使用目标组织上下文，结束后还原调用线程上下文。
            return action.get();
        } finally {
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
        }
    }

    /**
     * 从主数据请求报文读取目标组织 ID。
     *
     * @param detail 固化的 Saga 远程步骤
     * @return 主数据动作的目标组织 ID；非主数据动作或报文缺少组织时返回 null
     */
    private Long masterDataOrgId(SagaStep detail) {
        WmsActionTypeEnum action = WmsActionTypeEnum.of(detail.getActionType());
        if (action == null || !MASTER_DATA_ACTIONS.contains(action)) {
            return null;
        }
        JSONObject request = JSON.parseObject(detail.getRequestPayload());
        return request == null ? null : request.getLong("orgId");
    }

    /**
     * 按动作类型路由到对应 Feign 写接口。
     */
    @SuppressWarnings("unchecked")
    private RemoteStepResult doExecute(WmsActionTypeEnum action, SagaStep detail) {
        WarehouseOperationReqDto<?> request = parseRequest(action, detail.getRequestPayload());
        switch (action) {
            case ALLOCATE -> {
                BaseResult<AllocationSaveRespDto> result = remoteWmsOperateService
                        .saveAllocation((WarehouseOperationReqDto<AllocationSaveReqDto>) request);
                return handle(result, detail);
            }
            case PICK -> {
                BaseResult<PickConfirmRespDto> result = remoteWmsOperateService
                        .confirmPick((WarehouseOperationReqDto<PickConfirmReqDto>) request);
                return handle(result, detail);
            }
            case OUTBOUND -> {
                BaseResult<ShipmentConfirmRespDto> result = remoteWmsOperateService
                        .confirmShipment((WarehouseOperationReqDto<ShipmentConfirmReqDto>) request);
                return handle(result, detail);
            }
            case SUPPLY_RETURN_RESERVE_BATCH_ALLOCATE -> {
                BaseResult<ReserveAndBatchAllocateRespDto> result = remoteWmsOperateService
                        .reserveAndAllocateBatch((WarehouseOperationReqDto<ReserveAndBatchAllocateReqDto>) request);
                return handle(result, detail);
            }
            case PICK_AND_OUTBOUND -> {
                BaseResult<PickAndOutboundConfirmRespDto> result = remoteWmsOperateService
                        .pickAndConfirmShipment((WarehouseOperationReqDto<PickAndOutboundConfirmReqDto>) request);
                return handle(result, detail);
            }
            case RESERVE_ALLOCATE_PICK_AND_OUTBOUND -> {
                BaseResult<ReserveAllocatePickAndOutboundRespDto> result = remoteWmsOperateService
                        .reserveAllocatePickAndOutbound(
                                (WarehouseOperationReqDto<ReserveAllocatePickAndOutboundReqDto>) request);
                return handle(result, detail);
            }
            case RESERVE_AND_DETAIL_ALLOCATE -> {
                BaseResult<ReserveAndDetailAllocateRespDto> result = remoteWmsOperateService
                        .reserveAndAllocateDetail(
                                (WarehouseOperationReqDto<ReserveAndDetailAllocateReqDto>) request);
                return handle(result, detail);
            }
            case RESERVE_AND_ALLOCATE -> {
                BaseResult<ReserveAndAllocateRespDto> result = remoteWmsOperateService
                        .reserveAndAllocate((WarehouseOperationReqDto<ReserveAndAllocateReqDto>) request);
                return handle(result, detail);
            }
            case DIRECT_ALLOCATE_PICK_AND_OUTBOUND -> {
                BaseResult<DirectAllocatePickAndOutboundRespDto> result = remoteWmsOperateService
                        .directAllocatePickAndOutbound(
                                (WarehouseOperationReqDto<DirectAllocatePickAndOutboundReqDto>) request);
                return handle(result, detail);
            }
            case SALES_INVENTORY_REVOKE -> {
                BaseResult<SalesInventoryRevokeRespDto> result = remoteWmsOperateService
                        .revokeSalesInventory((WarehouseOperationReqDto<SalesInventoryRevokeReqDto>) request);
                return handle(result, detail);
            }
            case ALLOCATION_CANCEL -> {
                BaseResult<AllocationCancelRespDto> result = remoteWmsOperateService
                        .cancelAllocation((WarehouseOperationReqDto<AllocationCancelReqDto>) request);
                return handle(result, detail);
            }
            case PICK_CANCEL -> {
                BaseResult<PickCancelRespDto> result = remoteWmsOperateService
                        .cancelPick((WarehouseOperationReqDto<PickCancelReqDto>) request);
                return handle(result, detail);
            }
            case SHIPMENT_REVERSE -> {
                BaseResult<ShipmentReverseRespDto> result = remoteWmsOperateService
                        .reverseShipment((WarehouseOperationReqDto<ShipmentReverseReqDto>) request);
                return handle(result, detail);
            }
            case RESERVATION_RELEASE -> {
                BaseResult<ReservationReleaseRespDto> result = remoteWmsOperateService
                        .releaseReservation((WarehouseOperationReqDto<ReservationReleaseReqDto>) request);
                return handle(result, detail);
            }
            case RESERVE -> {
                BaseResult<ReservationCreateRespDto> result = remoteWmsOperateService
                        .reserve((WarehouseOperationReqDto<ReservationCreateReqDto>) request);
                return handle(result, detail);
            }
            case SALES_INVENTORY_COMMITMENT_ADJUST -> {
                BaseResult<SalesInventoryCommitmentAdjustRespDto> result = remoteWmsOperateService
                        .adjustSalesInventoryCommitment(
                                (WarehouseOperationReqDto<SalesInventoryCommitmentAdjustReqDto>) request);
                return handle(result, detail);
            }
            case INBOUND -> {
                BaseResult<InboundReceiptConfirmRespDto> result = remoteWmsOperateService
                        .confirmReceipt((WarehouseOperationReqDto<InboundReceiptConfirmReqDto>) request);
                return handle(result, detail);
            }
            case INBOUND_REVERSE -> {
                BaseResult<InboundReceiptReverseRespDto> result = remoteWmsOperateService
                        .reverseReceipt((WarehouseOperationReqDto<InboundReceiptReverseReqDto>) request);
                return handle(result, detail);
            }
            case INBOUND_AND_SUPPLEMENT_RESERVATION -> {
                BaseResult<InboundAndSupplementReservationRespDto> result = remoteWmsOperateService
                        .confirmReceiptAndSupplementReservation(
                                (WarehouseOperationReqDto<InboundAndSupplementReservationReqDto>) request);
                return handle(result, detail);
            }
            case GUARD_PREPARE -> {
                BaseResult<OperationGuardPrepareRespDto> result = remoteWmsOperateService
                        .prepareGuard((WarehouseOperationReqDto<OperationGuardPrepareReqDto>) request);
                return handle(result, detail);
            }
            case GUARD_COMMIT -> {
                BaseResult<OperationGuardCommitRespDto> result = remoteWmsOperateService
                        .commitGuard((WarehouseOperationReqDto<OperationGuardCommitReqDto>) request);
                return handle(result, detail);
            }
            case GUARD_CANCEL -> {
                BaseResult<OperationGuardCancelRespDto> result = remoteWmsOperateService
                        .cancelGuard((WarehouseOperationReqDto<OperationGuardCancelReqDto>) request);
                return handle(result, detail);
            }
            case COST_SYNC -> {
                BaseResult<CostResultSyncRespDto> result = remoteWmsOperateService
                        .syncCostResult((WarehouseOperationReqDto<CostResultSyncReqDto>) request);
                return handle(result, detail);
            }
            case TRANSIT -> {
                BaseResult<InTransitInventoryCreateRespDto> result = remoteWmsOperateService
                        .formInTransit((WarehouseOperationReqDto<InTransitInventoryCreateReqDto>) request);
                return handle(result, detail);
            }
            case ADJUST_TRANSIT -> {
                BaseResult<InTransitInventoryAdjustRespDto> result = remoteWmsOperateService
                        .adjustInTransit((WarehouseOperationReqDto<InTransitInventoryAdjustReqDto>) request);
                return handle(result, detail);
            }
            case TRANSIT_REVERSE -> {
                BaseResult<InTransitInventoryCloseRespDto> result = remoteWmsOperateService
                        .closeInTransit((WarehouseOperationReqDto<InTransitInventoryCloseReqDto>) request);
                return handle(result, detail);
            }
            case SKU_MODIFIED, WAREHOUSE_SYNC, WAREHOUSE_STATUS_SYNC, WAREHOUSE_DELETE_SYNC,
                 POSITION_SYNC, POSITION_STATUS_SYNC, POSITION_DELETE_SYNC -> {
                return doExecuteMasterData(action, detail, request);
            }
            default -> {
                return RemoteStepResult.rejected("WMS_SAGA_ACTION_UNSUPPORTED",
                        "Saga 动作类型未接入：" + action.getActionType());
            }
        }
    }

    /**
     * 主数据同步动作专用路由：SKU、仓库与仓位同步独立成组，避免单方法超长。
     */
    @SuppressWarnings("unchecked")
    private RemoteStepResult doExecuteMasterData(WmsActionTypeEnum action, SagaStep detail,
                                                 WarehouseOperationReqDto<?> request) {
        switch (action) {
            case SKU_MODIFIED -> {
                BaseResult<SkuBatchSyncRespDto> result = remoteWmsSkuService
                        .batchSyncModifiedFields((WarehouseOperationReqDto<SkuBatchSyncReqDto>) request);
                return handle(result, detail);
            }
            case WAREHOUSE_SYNC -> {
                BaseResult<WarehouseBatchSyncRespDto> result = remoteWmsWarehouseService
                        .batchSyncWarehouse((WarehouseOperationReqDto<WarehouseBatchSyncReqDto>) request);
                return handle(result, detail);
            }
            case WAREHOUSE_STATUS_SYNC -> {
                BaseResult<WarehouseBatchSyncRespDto> result = remoteWmsWarehouseService
                        .batchSyncWarehouseStatus((WarehouseOperationReqDto<WarehouseBatchStatusSyncReqDto>) request);
                return handle(result, detail);
            }
            case WAREHOUSE_DELETE_SYNC -> {
                BaseResult<WarehouseBatchSyncRespDto> result = remoteWmsWarehouseService
                        .batchDeleteWarehouse((WarehouseOperationReqDto<WarehouseBatchDeleteReqDto>) request);
                return handle(result, detail);
            }
            case POSITION_SYNC -> {
                BaseResult<PositionBatchSyncRespDto> result = remoteWmsWarehouseService
                        .batchSyncPosition((WarehouseOperationReqDto<PositionBatchSyncReqDto>) request);
                return handle(result, detail);
            }
            case POSITION_STATUS_SYNC -> {
                BaseResult<PositionBatchSyncRespDto> result = remoteWmsWarehouseService
                        .batchSyncPositionStatus((WarehouseOperationReqDto<PositionBatchStatusSyncReqDto>) request);
                return handle(result, detail);
            }
            case POSITION_DELETE_SYNC -> {
                BaseResult<PositionBatchSyncRespDto> result = remoteWmsWarehouseService
                        .batchDeletePosition((WarehouseOperationReqDto<PositionBatchDeleteReqDto>) request);
                return handle(result, detail);
            }
            default -> {
                return RemoteStepResult.rejected("WMS_SAGA_ACTION_UNSUPPORTED",
                        "Saga 动作类型未接入：" + action.getActionType());
            }
        }
    }

    /**
     * 统一处理 WMS 同步返回：成功、稳定业务拒绝；空响应视为结果未知。
     */
    private <T> RemoteStepResult handle(BaseResult<T> result, SagaStep detail) {
        if (result == null) {
            return RemoteStepResult.pending("WMS_EMPTY_RESPONSE", "WMS返回结果为空");
        }
        if (result.isSuccess()) {
            return successful(detail, result.getData(), null);
        }
        if (result.getCode() == WMS_OPERATION_FACT_ARCHIVED_CODE) {
            return RemoteStepResult.intervention(String.valueOf(result.getCode()), result.getMsg(), 2);
        }
        if (result.getCode() == WMS_OPERATION_MANUAL_REVIEW_CODE) {
            return RemoteStepResult.intervention(String.valueOf(result.getCode()), result.getMsg(), 4);
        }
        if (result.getCode() == WMS_OPERATION_NON_RETRYABLE_FAILURE_CODE) {
            return RemoteStepResult.rejected(String.valueOf(result.getCode()), result.getMsg(), 5);
        }
        if (result.getCode() == WMS_CONCURRENT_MODIFICATION_CODE) {
            // 并发冲突是瞬时拒绝：WMS 事务已回滚、无库存事实，按结果未知转入查询/重发链路，
            // 由恢复任务按原 operationId 幂等重发，避免一次瞬时冲突把 Saga 打成终态失败、单据滞留执行中
            return RemoteStepResult.pending(String.valueOf(result.getCode()), result.getMsg());
        }
        if (result.getCode() == WMS_STOCKTAKE_GUARDED_CODE) {
            // 盘点保护是暂时拒绝：库存事实未落地，盘点结束保护释放后同 operationId 重发即成功
            return RemoteStepResult.pending(String.valueOf(result.getCode()), result.getMsg());
        }
        if (result.getCode() >= 500 && result.getCode() < 600) {
            return recoverByQuery(detail, new IllegalStateException("WMS system error: " + result.getCode()));
        }
        return RemoteStepResult.rejected(String.valueOf(result.getCode()), result.getMsg());
    }

    /**
     * 写调用异常后按原 operationId 查询首次处理结果。
     *
     * <p>已成功则回放 actionResult；已拒绝返回稳定错误；未找到、处理中或查询异常均保持结果未知，
     * 由恢复任务继续同 ID 查询或重发。</p>
     */
    private RemoteStepResult recoverByQuery(SagaStep detail,
                                            RuntimeException originalException) {
        OperationResultReqDto query = new OperationResultReqDto();
        Long requestOrgId = masterDataOrgId(detail);
        query.setOrgId(requestOrgId == null ? detail.getOrgId() : requestOrgId);
        query.setOperationId(detail.getOperationId());
        try {
            BaseResult<OperationResultRespDto> response = remoteWmsQueryService.getOperationResult(query);
            if (response != null && response.getCode() == WMS_OPERATION_FACT_ARCHIVED_CODE) {
                return RemoteStepResult.intervention(String.valueOf(response.getCode()), response.getMsg(), 2);
            }
            if (response == null || !response.isSuccess() || response.getData() == null) {
                return pendingOf(detail, originalException);
            }
            OperationResultRespDto operationResult = response.getData();
            Integer operationStatus = operationResult.getOperationStatus();
            boolean effectiveMovement = Boolean.TRUE.equals(
                    operationResult.getInventoryMovementEffectiveFlag());
            if (Integer.valueOf(2).equals(operationStatus)) {
                return successful(detail, operationResult.getActionResult(), operationStatus);
            }
            if (effectiveMovement && (Integer.valueOf(3).equals(operationStatus)
                    || Integer.valueOf(4).equals(operationStatus)
                    || Integer.valueOf(5).equals(operationStatus))) {
                return RemoteStepResult.intervention("WMS_OPERATION_STATUS_FACT_CONFLICT",
                        "WMS失败状态与有效库存事实冲突", operationStatus);
            }
            if (Integer.valueOf(3).equals(operationStatus)
                    && WMS_CONCURRENT_MODIFICATION_I18N_KEY.equals(operationResult.getFailureCode())) {
                // 无库存事实的并发冲突拒绝记录：WMS 视拒绝为可恢复状态，同 operationId 重发会
                // 把记录 CAS 转回处理中重新执行；保持结果未知走幂等重发，不升级为稳定业务拒绝
                return RemoteStepResult.pending(operationResult.getFailureCode(),
                        operationResult.getFailureMessage(), operationStatus);
            }
            if (Integer.valueOf(3).equals(operationStatus)
                    && WMS_STOCKTAKE_GUARDED_I18N_KEY.equals(operationResult.getFailureCode())) {
                // 盘点保护拒绝记录同为暂时拒绝：盘点结束保护释放后同 operationId 重发即成功，
                // 保持结果未知走幂等重发，不升级为稳定业务拒绝
                return RemoteStepResult.pending(operationResult.getFailureCode(),
                        operationResult.getFailureMessage(), operationStatus);
            }
            if (Integer.valueOf(3).equals(operationStatus)
                    || Integer.valueOf(5).equals(operationStatus)) {
                return RemoteStepResult.rejected(operationResult.getFailureCode(),
                        operationResult.getFailureMessage(), operationStatus);
            }
            if (Integer.valueOf(4).equals(operationStatus)) {
                return RemoteStepResult.intervention(operationResult.getFailureCode(),
                        operationResult.getFailureMessage(), operationStatus);
            }
            return RemoteStepResult.pending("WMS_RESULT_UNKNOWN",
                    originalException.getMessage(), operationStatus);
        } catch (RuntimeException queryException) {
            log.warn("WMS Saga 结果查询失败，operationId={}", detail.getOperationId(), queryException);
            return pendingOf(detail, originalException);
        }
    }

    /**
     * 校验动作成功回执与冻结请求的一致性。
     *
     * <p>库存分配是一张执行单的一次批量动作，成功回执必须完整覆盖全部需求行，且每行
     * 足额分配。校验失败进入人工修复态，不能把不完整结果继续交给后续业务步骤。</p>
     *
     * @param detail          Saga 远程步骤
     * @param data            WMS 动作成功结果
     * @param operationStatus 查询恢复得到的 WMS 请求状态
     * @return 已校验的成功结果，或需要人工处理的结果
     */
    private RemoteStepResult successful(SagaStep detail, Object data, Integer operationStatus) {
        WmsActionTypeEnum action = WmsActionTypeEnum.of(detail.getActionType());
        if (WmsActionTypeEnum.ALLOCATE.equals(action) && !validAllocationResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_ALLOCATION_RESULT_INVALID",
                    "库存分配成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.PICK.equals(action) && !validPickResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_PICK_RESULT_INVALID",
                    "整单拣货成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.OUTBOUND.equals(action) && !validOutboundResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_OUTBOUND_RESULT_INVALID",
                    "整单出库成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.DIRECT_ALLOCATE_PICK_AND_OUTBOUND.equals(action)
                && !validDirectOutboundResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_DIRECT_OUTBOUND_RESULT_INVALID",
                    "直发分配拣货出库成功回执与请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.RESERVE_ALLOCATE_PICK_AND_OUTBOUND.equals(action)
                && !validReserveAllocatePickAndOutboundResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_OTHER_OUTBOUND_RESULT_INVALID",
                    "占用分配拣货出库成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.RESERVE_AND_DETAIL_ALLOCATE.equals(action)
                && !validReserveAndDetailAllocateResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_OTHER_OUTBOUND_ALLOCATE_RESULT_INVALID",
                    "占用分配成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.RESERVE_AND_ALLOCATE.equals(action)
                && !validReserveAndAllocateResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_RESERVE_ALLOCATE_RESULT_INVALID",
                    "占用并分配成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.SALES_INVENTORY_REVOKE.equals(action)
                && !validSalesInventoryRevokeResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_SALES_REVOKE_RESULT_INVALID",
                    "销售库存整单撤回成功回执与请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.ALLOCATION_CANCEL.equals(action) && !validAllocationCancelResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_ALLOCATION_CANCEL_RESULT_INVALID",
                    "取消分配成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.PICK_CANCEL.equals(action) && !validPickCancelResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_PICK_CANCEL_RESULT_INVALID",
                    "撤销拣货成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.SHIPMENT_REVERSE.equals(action) && !validShipmentReverseResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_SHIPMENT_REVERSE_RESULT_INVALID",
                    "冲销出库成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.RESERVATION_RELEASE.equals(action) && !validReservationReleaseResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_RESERVATION_RELEASE_RESULT_INVALID",
                    "释放占用成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.RESERVE.equals(action) && !validReserveResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_RESERVE_RESULT_INVALID",
                    "创建占用成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.SALES_INVENTORY_COMMITMENT_ADJUST.equals(action)
                && !validCommitmentAdjustResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_COMMITMENT_ADJUST_RESULT_INVALID",
                    "销售库存承诺调整成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.INBOUND.equals(action) && !validInboundResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_INBOUND_RESULT_INVALID",
                    "确认入库成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.INBOUND_AND_SUPPLEMENT_RESERVATION.equals(action)
                && !validInboundSupplementResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_INBOUND_SUPPLEMENT_RESULT_INVALID",
                    "入库并补占成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.INBOUND_REVERSE.equals(action) && !validInboundReverseResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_INBOUND_REVERSE_RESULT_INVALID",
                    "冲销入库成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.TRANSIT_REVERSE.equals(action) && !validTransitCloseResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_TRANSIT_CLOSE_RESULT_INVALID",
                    "在途冲销成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.GUARD_PREPARE.equals(action) && !validGuardPrepareResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_GUARD_PREPARE_RESULT_INVALID",
                    "门禁准备成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.GUARD_COMMIT.equals(action) && !validGuardEndResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_GUARD_COMMIT_RESULT_INVALID",
                    "门禁提交成功回执与冻结请求不一致", operationStatus);
        }
        if (WmsActionTypeEnum.GUARD_CANCEL.equals(action) && !validGuardEndResult(detail, data)) {
            return RemoteStepResult.intervention("WMS_SAGA_GUARD_CANCEL_RESULT_INVALID",
                    "门禁取消成功回执与冻结请求不一致", operationStatus);
        }
        return operationStatus == null
                ? RemoteStepResult.success(data)
                : RemoteStepResult.success(data, operationStatus);
    }

    /**
     * 校验普通销售整单出库结果。
     *
     * @param detail Saga 远程步骤
     * @param data   WMS 出库回执
     * @return 是否与冻结请求完全一致
     */
    @SuppressWarnings("unchecked")
    private boolean validOutboundResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<ShipmentConfirmReqDto> request =
                (WarehouseOperationReqDto<ShipmentConfirmReqDto>) parseRequest(
                        WmsActionTypeEnum.OUTBOUND, detail.getRequestPayload());
        ShipmentConfirmRespDto response = data instanceof ShipmentConfirmRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), ShipmentConfirmRespDto.class);
        if (request.getData() == null || request.getData().getShipmentItems() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || response.getItems() == null
                || response.getItems().size() != request.getData().getShipmentItems().size()) {
            return false;
        }
        Map<String, BigDecimal> expected = new HashMap<>();
        for (ShipmentConfirmItemDto item : request.getData().getShipmentItems()) {
            String lineKey = item == null || item.getSourceBillProduct() == null
                    ? null : item.getSourceBillProduct().getLineKey();
            if (lineKey == null || lineKey.isBlank() || item.getOutboundQuantity() == null
                    || item.getOutboundQuantity().signum() <= 0
                    || expected.put(lineKey, item.getOutboundQuantity()) != null) {
                return false;
            }
        }
        Set<String> returned = new HashSet<>();
        for (ShipmentConfirmItemRespDto item : response.getItems()) {
            BigDecimal quantity = item == null ? null : expected.get(item.getLineKey());
            if (quantity == null || !returned.add(item.getLineKey())
                    || item.getOutboundQuantity() == null
                    || item.getOutboundQuantity().compareTo(quantity) != 0
                    || item.getStatus() == null || (item.getStatus() != 0 && item.getStatus() != 1)) {
                return false;
            }
        }
        return returned.size() == expected.size();
    }

    /**
     * 校验整单批量分配结果。
     *
     * @param detail Saga 远程步骤
     * @param data   WMS 分配回执
     * @return 是否与冻结请求完全一致
     */
    @SuppressWarnings("unchecked")
    private boolean validAllocationResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<AllocationSaveReqDto> request =
                (WarehouseOperationReqDto<AllocationSaveReqDto>) parseRequest(
                        WmsActionTypeEnum.ALLOCATE, detail.getRequestPayload());
        AllocationSaveRespDto response = data instanceof AllocationSaveRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), AllocationSaveRespDto.class);
        if (request.getData() == null || request.getData().getDemandItems() == null
                || response == null || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || response.getItems() == null
                || response.getItems().size() != request.getData().getDemandItems().size()) {
            return false;
        }
        Map<String, BigDecimal> expectedQuantity = new HashMap<>();
        for (AllocationDemandItemDto demand : request.getData().getDemandItems()) {
            String lineKey = demand.getReservationBillProduct() == null
                    ? null : demand.getReservationBillProduct().getLineKey();
            if (lineKey == null || lineKey.isBlank() || demand.getDemandQuantity() == null
                    || demand.getDemandQuantity().signum() <= 0
                    || expectedQuantity.put(lineKey, demand.getDemandQuantity()) != null) {
                return false;
            }
        }
        Set<String> returnedKeys = new HashSet<>();
        for (AllocationSaveItemRespDto item : response.getItems()) {
            if (item == null) {
                return false;
            }
            BigDecimal expected = expectedQuantity.get(item.getLineKey());
            if (expected == null || !returnedKeys.add(item.getLineKey())
                    || item.getAllocatedQuantity() == null
                    || item.getAllocatedQuantity().compareTo(expected) != 0
                    || item.getUnallocatedQuantity() == null
                    || item.getUnallocatedQuantity().signum() != 0) {
                return false;
            }
        }
        return returnedKeys.size() == expectedQuantity.size();
    }

    /**
     * 校验盘亏整单占用、分配、拣货并出库结果。
     */
    @SuppressWarnings("unchecked")
    private boolean validReserveAllocatePickAndOutboundResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<ReserveAllocatePickAndOutboundReqDto> request =
                (WarehouseOperationReqDto<ReserveAllocatePickAndOutboundReqDto>) parseRequest(
                        WmsActionTypeEnum.RESERVE_ALLOCATE_PICK_AND_OUTBOUND, detail.getRequestPayload());
        ReserveAllocatePickAndOutboundRespDto response = data instanceof ReserveAllocatePickAndOutboundRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), ReserveAllocatePickAndOutboundRespDto.class);
        if (request.getData() == null || request.getData().getItems() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || response.getItems() == null
                || response.getItems().size() != request.getData().getItems().size()) {
            return false;
        }
        for (int index = 0; index < request.getData().getItems().size(); index++) {
            ReserveAllocatePickAndOutboundItemDto requested = request.getData().getItems().get(index);
            ReserveAllocatePickAndOutboundItemRespDto actual = response.getItems().get(index);
            String lineKey = requested == null || requested.getSourceBillProduct() == null
                    ? null : requested.getSourceBillProduct().getLineKey();
            if (lineKey == null || lineKey.isBlank() || requested.getOutboundQuantity() == null
                    || requested.getOutboundQuantity().signum() <= 0 || actual == null
                    || !Objects.equals(lineKey, actual.getLineKey())
                    || !sameQuantity(requested.getOutboundQuantity(), actual.getReservedQuantity())
                    || !sameQuantity(requested.getOutboundQuantity(), actual.getAllocatedQuantity())
                    || !sameQuantity(requested.getOutboundQuantity(), actual.getPickedQuantity())
                    || !sameQuantity(requested.getOutboundQuantity(), actual.getOutboundQuantity())
                    || !Integer.valueOf(1).equals(actual.getStatus())) {
                return false;
            }
        }
        return true;
    }

    /**
     * 校验占用并按仓位批次分配结果。
     */
    @SuppressWarnings("unchecked")
    private boolean validReserveAndDetailAllocateResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<ReserveAndDetailAllocateReqDto> request =
                (WarehouseOperationReqDto<ReserveAndDetailAllocateReqDto>) parseRequest(
                        WmsActionTypeEnum.RESERVE_AND_DETAIL_ALLOCATE, detail.getRequestPayload());
        ReserveAndDetailAllocateRespDto response = data instanceof ReserveAndDetailAllocateRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), ReserveAndDetailAllocateRespDto.class);
        if (request.getData() == null || request.getData().getItems() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || response.getItems() == null
                || response.getItems().size() != request.getData().getItems().size()) {
            return false;
        }
        for (int index = 0; index < request.getData().getItems().size(); index++) {
            ReserveAndDetailAllocateItemDto requested = request.getData().getItems().get(index);
            ReserveAndDetailAllocateItemRespDto actual = response.getItems().get(index);
            String lineKey = requested == null || requested.getSourceBillProduct() == null
                    ? null : requested.getSourceBillProduct().getLineKey();
            if (lineKey == null || lineKey.isBlank() || actual == null
                    || !Objects.equals(lineKey, actual.getLineKey())
                    || !sameQuantity(requested.getTargetAllocationQuantity(), actual.getAllocatedQuantity())
                    || !sameQuantity(requested.getTargetReservationQuantity(), actual.getReservedQuantity())
                    || !Integer.valueOf(1).equals(actual.getStatus())) {
                return false;
            }
        }
        return true;
    }

    /**
     * 校验生产、委外辅料占用并分配结果。
     */
    @SuppressWarnings("unchecked")
    private boolean validReserveAndAllocateResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<ReserveAndAllocateReqDto> request =
                (WarehouseOperationReqDto<ReserveAndAllocateReqDto>) parseRequest(
                        WmsActionTypeEnum.RESERVE_AND_ALLOCATE, detail.getRequestPayload());
        ReserveAndAllocateRespDto response = data instanceof ReserveAndAllocateRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), ReserveAndAllocateRespDto.class);
        if (request.getData() == null || request.getData().getItems() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || response.getItems() == null
                || response.getItems().size() != request.getData().getItems().size()) {
            return false;
        }
        for (int index = 0; index < request.getData().getItems().size(); index++) {
            ReserveAndAllocateItemDto requested = request.getData().getItems().get(index);
            ReserveAndAllocateItemRespDto actual = response.getItems().get(index);
            String lineKey = requested == null || requested.getSourceBillProduct() == null
                    ? null : requested.getSourceBillProduct().getLineKey();
            if (lineKey == null || lineKey.isBlank() || actual == null
                    || !Objects.equals(lineKey, actual.getLineKey())
                    || !sameQuantity(requested.getTargetAllocationQuantity(), actual.getAllocatedQuantity())
                    || !sameQuantity(requested.getTargetReservationQuantity(), actual.getReservedQuantity())
                    || !Integer.valueOf(1).equals(actual.getStatus())) {
                return false;
            }
        }
        return true;
    }

    /**
     * 校验供货计划创建占用结果，确保每个占用行的行键与目标占用数量完整落位。
     */
    @SuppressWarnings("unchecked")
    private boolean validReserveResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<ReservationCreateReqDto> request =
                (WarehouseOperationReqDto<ReservationCreateReqDto>) parseRequest(
                        WmsActionTypeEnum.RESERVE, detail.getRequestPayload());
        ReservationCreateRespDto response = data instanceof ReservationCreateRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), ReservationCreateRespDto.class);
        if (request.getData() == null || request.getData().getReservationItems() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || response.getItems() == null
                || response.getItems().size() != request.getData().getReservationItems().size()) {
            return false;
        }
        Map<String, BigDecimal> expected = new HashMap<>();
        for (ReservationCreateItemDto item : request.getData().getReservationItems()) {
            String lineKey = item == null || item.getReservationBillProduct() == null
                    ? null : item.getReservationBillProduct().getLineKey();
            if (lineKey == null || lineKey.isBlank() || item.getTargetReservationQuantity() == null
                    || expected.put(lineKey, item.getTargetReservationQuantity()) != null) {
                return false;
            }
        }
        Set<String> returned = new HashSet<>();
        for (ReservationCreateItemRespDto item : response.getItems()) {
            BigDecimal quantity = item == null ? null : expected.get(item.getLineKey());
            if (quantity == null || !returned.add(item.getLineKey()) || item.getStatus() == null
                    || !sameQuantity(quantity, item.getTargetReservationQuantity())) {
                return false;
            }
        }
        return returned.size() == expected.size();
    }

    /**
     * 校验供货计划销售库存承诺调整结果，行集合口径与动作 40 的承诺调整子请求校验一致。
     */
    @SuppressWarnings("unchecked")
    private boolean validCommitmentAdjustResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<SalesInventoryCommitmentAdjustReqDto> request =
                (WarehouseOperationReqDto<SalesInventoryCommitmentAdjustReqDto>) parseRequest(
                        WmsActionTypeEnum.SALES_INVENTORY_COMMITMENT_ADJUST, detail.getRequestPayload());
        SalesInventoryCommitmentAdjustRespDto response = data instanceof SalesInventoryCommitmentAdjustRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), SalesInventoryCommitmentAdjustRespDto.class);
        if (request.getData() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || safeList(request.getData().getItems()).size() != safeList(response.getItems()).size()) {
            return false;
        }
        Set<String> expected = new HashSet<>();
        for (SalesInventoryCommitmentAdjustItemDto item : safeList(request.getData().getItems())) {
            String key = item == null || item.getReservationBillProduct() == null
                    ? null : item.getReservationBillProduct().getLineKey();
            if (key == null || key.isBlank() || !expected.add(key + "|" + item.getStockUpType())) {
                return false;
            }
        }
        Set<String> actual = new HashSet<>();
        for (SalesInventoryCommitmentAdjustItemRespDto item : safeList(response.getItems())) {
            if (item == null || item.getLineKey() == null || item.getLineKey().isBlank()
                    || item.getBeforeTotalQuantity() == null || item.getAfterTotalQuantity() == null
                    || item.getReleasedQuantity() == null || item.getReleasedQuantity().signum() < 0
                    || !actual.add(item.getLineKey() + "|" + item.getStockUpType())) {
                return false;
            }
        }
        return expected.equals(actual);
    }

    /**
     * 校验拣配包装单整单拣货结果。
     *
     * @param detail Saga 远程步骤
     * @param data   WMS 拣货回执
     * @return 是否与冻结请求完全一致
     */
    @SuppressWarnings("unchecked")
    private boolean validPickResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<PickConfirmReqDto> request =
                (WarehouseOperationReqDto<PickConfirmReqDto>) parseRequest(
                        WmsActionTypeEnum.PICK, detail.getRequestPayload());
        PickConfirmRespDto response = data instanceof PickConfirmRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), PickConfirmRespDto.class);
        if (request.getData() == null || request.getData().getPickItems() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || response.getItems() == null
                || response.getItems().size() != request.getData().getPickItems().size()) {
            return false;
        }
        Map<String, BigDecimal> expected = new HashMap<>();
        for (PickConfirmItemDto item : request.getData().getPickItems()) {
            String lineKey = item == null || item.getExecutionBillProduct() == null
                    ? null : item.getExecutionBillProduct().getLineKey();
            if (lineKey == null || lineKey.isBlank() || item.getPickQuantity() == null
                    || item.getPickQuantity().signum() <= 0 || expected.put(lineKey, item.getPickQuantity()) != null) {
                return false;
            }
        }
        Set<String> returned = new HashSet<>();
        for (PickConfirmItemRespDto item : response.getItems()) {
            BigDecimal quantity = item == null ? null : expected.get(item.getLineKey());
            if (quantity == null || !returned.add(item.getLineKey()) || item.getPickedQuantity() == null
                    || item.getPickedQuantity().compareTo(quantity) != 0
                    || !Integer.valueOf(0).equals(item.getStatus())) {
                return false;
            }
        }
        return returned.size() == expected.size();
    }

    /**
     * 校验直发整单组合动作回执，确保动作 5、7、9 均足额完成且行集合完整。
     */
    @SuppressWarnings("unchecked")
    private boolean validDirectOutboundResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<DirectAllocatePickAndOutboundReqDto> request =
                (WarehouseOperationReqDto<DirectAllocatePickAndOutboundReqDto>) parseRequest(
                        WmsActionTypeEnum.DIRECT_ALLOCATE_PICK_AND_OUTBOUND,
                        detail.getRequestPayload());
        DirectAllocatePickAndOutboundRespDto response = data instanceof DirectAllocatePickAndOutboundRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), DirectAllocatePickAndOutboundRespDto.class);
        if (request.getData() == null || request.getData().getItems() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || response.getItems() == null || response.getItems().size() != request.getData().getItems().size()) {
            return false;
        }
        Map<String, BigDecimal> expected = new HashMap<>();
        for (DirectAllocatePickAndOutboundItemDto item : request.getData().getItems()) {
            String lineKey = item == null || item.getReservationBillProduct() == null
                    ? null : item.getReservationBillProduct().getLineKey();
            if (lineKey == null || lineKey.isBlank() || item.getQuantity() == null
                    || item.getQuantity().signum() <= 0 || expected.put(lineKey, item.getQuantity()) != null) {
                return false;
            }
        }
        Set<String> returned = new HashSet<>();
        for (DirectAllocatePickAndOutboundItemRespDto item : response.getItems()) {
            BigDecimal quantity = item == null ? null : expected.get(item.getLineKey());
            if (quantity == null || !returned.add(item.getLineKey()) || !Integer.valueOf(1).equals(item.getStatus())
                    || item.getAllocatedQuantity() == null || item.getAllocatedQuantity().compareTo(quantity) != 0
                    || item.getUnallocatedQuantity() == null || item.getUnallocatedQuantity().signum() != 0
                    || item.getPickedQuantity() == null || item.getPickedQuantity().compareTo(quantity) != 0
                    || item.getOutboundQuantity() == null || item.getOutboundQuantity().compareTo(quantity) != 0) {
                return false;
            }
        }
        return returned.size() == expected.size();
    }

    /**
     * 校验销售库存整单撤回回执，确保每个合并子请求均被完整处理。
     */
    @SuppressWarnings("unchecked")
    private boolean validSalesInventoryRevokeResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<SalesInventoryRevokeReqDto> request =
                (WarehouseOperationReqDto<SalesInventoryRevokeReqDto>) parseRequest(
                        WmsActionTypeEnum.SALES_INVENTORY_REVOKE, detail.getRequestPayload());
        SalesInventoryRevokeRespDto response = data instanceof SalesInventoryRevokeRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), SalesInventoryRevokeRespDto.class);
        if (request.getData() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || safeList(request.getData().getShipmentReversals()).size()
                != safeList(response.getShipmentReversals()).size()
                || safeList(request.getData().getPickCancellations()).size()
                != safeList(response.getPickCancellations()).size()
                || safeList(request.getData().getAllocationCancellations()).size()
                != safeList(response.getAllocationCancellations()).size()
                || safeList(request.getData().getCommitmentAdjustments()).size()
                != safeList(response.getCommitmentAdjustments()).size()) {
            return false;
        }
        return validShipmentReversals(detail.getOperationId(), request.getData().getShipmentReversals(),
                response.getShipmentReversals())
                && validPickCancellations(detail.getOperationId(), request.getData().getPickCancellations(),
                response.getPickCancellations())
                && validAllocationCancellations(detail.getOperationId(),
                request.getData().getAllocationCancellations(), response.getAllocationCancellations())
                && validCommitmentAdjustments(detail.getOperationId(), request.getData().getCommitmentAdjustments(),
                response.getCommitmentAdjustments());
    }

    /**
     * 校验全部冲销出库子请求。
     */
    private boolean validShipmentReversals(String operationId, List<ShipmentReverseReqDto> requests,
                                           List<ShipmentReverseRespDto> responses) {
        for (int index = 0; index < safeList(requests).size(); index++) {
            ShipmentReverseReqDto request = requests.get(index);
            ShipmentReverseRespDto response = responses.get(index);
            Map<String, BigDecimal> expected = new HashMap<>();
            if (request == null || response == null || !Objects.equals(operationId, response.getOperationId())) {
                return false;
            }
            for (ShipmentReverseItemDto item : safeList(request.getReverseItems())) {
                String key = item == null || item.getSourceBillProduct() == null
                        ? null : item.getSourceBillProduct().getLineKey();
                if (!putExpected(expected, key, item == null ? null : item.getReverseQuantity())) {
                    return false;
                }
            }
            Map<String, BigDecimal> actual = new HashMap<>();
            for (ShipmentReverseItemRespDto item : safeList(response.getItems())) {
                if (item == null || !putActual(actual, item.getLineKey(), item.getReversedQuantity())) {
                    return false;
                }
            }
            if (!sameQuantities(expected, actual)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 校验全部撤销拣货子请求。
     */
    private boolean validPickCancellations(String operationId, List<PickCancelReqDto> requests,
                                           List<PickCancelRespDto> responses) {
        for (int index = 0; index < safeList(requests).size(); index++) {
            PickCancelReqDto request = requests.get(index);
            PickCancelRespDto response = responses.get(index);
            Map<String, BigDecimal> expected = new HashMap<>();
            if (request == null || response == null || !Objects.equals(operationId, response.getOperationId())) {
                return false;
            }
            for (PickCancelItemDto item : safeList(request.getCancelItems())) {
                String key = item == null || item.getReservationBillProduct() == null
                        ? null : item.getReservationBillProduct().getLineKey();
                if (!putExpected(expected, key, item == null ? null : item.getCancelQuantity())) {
                    return false;
                }
            }
            Map<String, BigDecimal> actual = new HashMap<>();
            for (PickCancelItemRespDto item : safeList(response.getItems())) {
                if (item == null || !putActual(actual, item.getLineKey(), item.getCanceledQuantity())) {
                    return false;
                }
            }
            if (!sameQuantities(expected, actual)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 校验全部取消分配子请求。
     */
    private boolean validAllocationCancellations(String operationId, List<AllocationCancelReqDto> requests,
                                                 List<AllocationCancelRespDto> responses) {
        for (int index = 0; index < safeList(requests).size(); index++) {
            AllocationCancelReqDto request = requests.get(index);
            AllocationCancelRespDto response = responses.get(index);
            Map<String, BigDecimal> expected = new HashMap<>();
            if (request == null || response == null || !Objects.equals(operationId, response.getOperationId())) {
                return false;
            }
            for (AllocationCancelItemDto item : safeList(request.getCancelItems())) {
                String key = item == null || item.getReservationBillProduct() == null
                        ? null : item.getReservationBillProduct().getLineKey();
                if (!putExpected(expected, key, item == null ? null : item.getCancelQuantity())) {
                    return false;
                }
            }
            Map<String, BigDecimal> actual = new HashMap<>();
            for (AllocationCancelItemRespDto item : safeList(response.getItems())) {
                if (item == null || !putActual(actual, item.getLineKey(), item.getCanceledQuantity())) {
                    return false;
                }
            }
            if (!sameQuantities(expected, actual)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 校验销售承诺调整子请求的行集合。
     */
    private boolean validCommitmentAdjustments(String operationId, List<SalesInventoryCommitmentAdjustReqDto> requests,
                                               List<SalesInventoryCommitmentAdjustRespDto> responses) {
        for (int index = 0; index < safeList(requests).size(); index++) {
            SalesInventoryCommitmentAdjustReqDto request = requests.get(index);
            SalesInventoryCommitmentAdjustRespDto response = responses.get(index);
            if (request == null || response == null || !Objects.equals(operationId, response.getOperationId())
                    || safeList(request.getItems()).size() != safeList(response.getItems()).size()) {
                return false;
            }
            Set<String> expected = new HashSet<>();
            for (SalesInventoryCommitmentAdjustItemDto item : safeList(request.getItems())) {
                String key = item == null || item.getReservationBillProduct() == null
                        ? null : item.getReservationBillProduct().getLineKey();
                if (key == null || key.isBlank() || !expected.add(key + "|" + item.getStockUpType())) {
                    return false;
                }
            }
            Set<String> actual = new HashSet<>();
            for (SalesInventoryCommitmentAdjustItemRespDto item : safeList(response.getItems())) {
                if (item == null || item.getLineKey() == null || item.getLineKey().isBlank()
                        || item.getBeforeTotalQuantity() == null || item.getAfterTotalQuantity() == null
                        || item.getReleasedQuantity() == null || item.getReleasedQuantity().signum() < 0
                        || !actual.add(item.getLineKey() + "|" + item.getStockUpType())) {
                    return false;
                }
            }
            if (!expected.equals(actual)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 校验取消分配整单回执，确保每个来源行的取消量与冻结请求一致。
     */
    @SuppressWarnings("unchecked")
    private boolean validAllocationCancelResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<AllocationCancelReqDto> request =
                (WarehouseOperationReqDto<AllocationCancelReqDto>) parseRequest(
                        WmsActionTypeEnum.ALLOCATION_CANCEL, detail.getRequestPayload());
        AllocationCancelRespDto response = data instanceof AllocationCancelRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), AllocationCancelRespDto.class);
        if (request.getData() == null || request.getData().getCancelItems() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || response.getItems() == null
                || response.getItems().size() != request.getData().getCancelItems().size()) {
            return false;
        }
        Map<String, BigDecimal> expected = new HashMap<>();
        for (AllocationCancelItemDto item : request.getData().getCancelItems()) {
            String lineKey = item == null || item.getReservationBillProduct() == null
                    ? null : item.getReservationBillProduct().getLineKey();
            if (lineKey == null || lineKey.isBlank() || item.getCancelQuantity() == null
                    || item.getCancelQuantity().signum() <= 0
                    || expected.put(lineKey, item.getCancelQuantity()) != null) {
                return false;
            }
        }
        return matchesLineQuantities(expected, response.getItems(),
                AllocationCancelItemRespDto::getLineKey, AllocationCancelItemRespDto::getCanceledQuantity);
    }

    /**
     * 校验撤销拣货整单回执，确保每个来源行的撤销量与冻结请求一致。
     */
    @SuppressWarnings("unchecked")
    private boolean validPickCancelResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<PickCancelReqDto> request =
                (WarehouseOperationReqDto<PickCancelReqDto>) parseRequest(
                        WmsActionTypeEnum.PICK_CANCEL, detail.getRequestPayload());
        PickCancelRespDto response = data instanceof PickCancelRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), PickCancelRespDto.class);
        if (request.getData() == null || request.getData().getCancelItems() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || response.getItems() == null
                || response.getItems().size() != request.getData().getCancelItems().size()) {
            return false;
        }
        Map<String, BigDecimal> expected = new HashMap<>();
        for (PickCancelItemDto item : request.getData().getCancelItems()) {
            String lineKey = item == null || item.getReservationBillProduct() == null
                    ? null : item.getReservationBillProduct().getLineKey();
            if (lineKey == null || lineKey.isBlank() || item.getCancelQuantity() == null
                    || item.getCancelQuantity().signum() <= 0
                    || expected.put(lineKey, item.getCancelQuantity()) != null) {
                return false;
            }
        }
        return matchesLineQuantities(expected, response.getItems(),
                PickCancelItemRespDto::getLineKey, PickCancelItemRespDto::getCanceledQuantity);
    }

    /**
     * 校验冲销出库整单回执，确保每个来源行的冲销量与冻结请求一致。
     */
    @SuppressWarnings("unchecked")
    private boolean validShipmentReverseResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<ShipmentReverseReqDto> request =
                (WarehouseOperationReqDto<ShipmentReverseReqDto>) parseRequest(
                        WmsActionTypeEnum.SHIPMENT_REVERSE, detail.getRequestPayload());
        ShipmentReverseRespDto response = data instanceof ShipmentReverseRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), ShipmentReverseRespDto.class);
        if (request.getData() == null || request.getData().getReverseItems() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || response.getItems() == null
                || response.getItems().size() != request.getData().getReverseItems().size()) {
            return false;
        }
        Map<String, BigDecimal> expected = new HashMap<>();
        for (ShipmentReverseItemDto item : request.getData().getReverseItems()) {
            String lineKey = item == null || item.getSourceBillProduct() == null
                    ? null : item.getSourceBillProduct().getLineKey();
            if (lineKey == null || lineKey.isBlank() || item.getReverseQuantity() == null
                    || item.getReverseQuantity().signum() <= 0
                    || expected.put(lineKey, item.getReverseQuantity()) != null) {
                return false;
            }
        }
        return matchesLineQuantities(expected, response.getItems(),
                ShipmentReverseItemRespDto::getLineKey, ShipmentReverseItemRespDto::getReversedQuantity);
    }

    /**
     * 校验释放占用整单回执，确保每个来源行的释放量与冻结请求一致。
     */
    @SuppressWarnings("unchecked")
    private boolean validReservationReleaseResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<ReservationReleaseReqDto> request =
                (WarehouseOperationReqDto<ReservationReleaseReqDto>) parseRequest(
                        WmsActionTypeEnum.RESERVATION_RELEASE, detail.getRequestPayload());
        ReservationReleaseRespDto response = data instanceof ReservationReleaseRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), ReservationReleaseRespDto.class);
        if (request.getData() == null || request.getData().getReleaseItems() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || response.getItems() == null
                || response.getItems().size() != request.getData().getReleaseItems().size()) {
            return false;
        }
        Map<String, BigDecimal> expected = new HashMap<>();
        for (ReservationReleaseItemDto item : request.getData().getReleaseItems()) {
            String lineKey = item == null || item.getReservationBillProduct() == null
                    ? null : item.getReservationBillProduct().getLineKey();
            if (lineKey == null || lineKey.isBlank() || item.getReleaseQuantity() == null
                    || item.getReleaseQuantity().signum() <= 0
                    || expected.put(lineKey, item.getReleaseQuantity()) != null) {
                return false;
            }
        }
        return matchesLineQuantities(expected, response.getItems(),
                ReservationReleaseItemRespDto::getLineKey, ReservationReleaseItemRespDto::getReleasedQuantity);
    }

    /**
     * 校验确认入库整单回执；回执行按仓位明细展开，同一产品行 lineKey 可重复出现，
     * 按行键聚合实收量与请求比对，并校验仓位、批次、入库类别、在途冲减量、状态和未知额外行。
     *
     * <p>回执行不含 pdId/skuPdId，行级锚定依赖 lineKey 与请求行一一对应。</p>
     */
    @SuppressWarnings("unchecked")
    private boolean validInboundResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<InboundReceiptConfirmReqDto> request =
                (WarehouseOperationReqDto<InboundReceiptConfirmReqDto>) parseRequest(
                        WmsActionTypeEnum.INBOUND, detail.getRequestPayload());
        InboundReceiptConfirmRespDto response = data instanceof InboundReceiptConfirmRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), InboundReceiptConfirmRespDto.class);
        if (request.getData() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || response.getItems() == null) {
            return false;
        }
        Integer inboundBillType = request.getData().getInboundBill() == null
                ? null : request.getData().getInboundBill().getInboundBillType();
        if (Objects.equals(inboundBillType, BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue())
                || Objects.equals(inboundBillType, BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue())) {
            return validSaleReturnInboundResult(request, response);
        }
        if (request.getData().getReceiptItems() == null || request.getData().getPositionItems() == null) {
            return false;
        }
        Map<String, InboundPositionItemDto> expectedByDetail = new HashMap<>();
        for (InboundPositionItemDto position : request.getData().getPositionItems()) {
            if (position == null || position.getDetailKey() == null || position.getDetailKey().isBlank()
                    || position.getQuantity() == null || position.getQuantity().signum() <= 0
                    || expectedByDetail.put(position.getDetailKey(), position) != null) {
                return false;
            }
        }
        Map<String, String> lineByDetail = inboundLineByDetail(request.getData().getExternalBatchItems(),
                expectedByDetail.keySet());
        if (lineByDetail == null || response.getItems().size() != expectedByDetail.size()) {
            return false;
        }
        Map<String, BigDecimal> expectedByLine = new HashMap<>();
        Map<String, Integer> expectedCategories = new HashMap<>();
        Map<String, BigDecimal> expectedOffsets = new HashMap<>();
        for (InboundReceiptItemDto item : request.getData().getReceiptItems()) {
            String lineKey = item == null || item.getInboundBillProduct() == null
                    ? null : item.getInboundBillProduct().getLineKey();
            if (lineKey == null || lineKey.isBlank() || item.getReceivedQuantity() == null
                    || item.getReceivedQuantity().signum() <= 0 || item.getReceiptCategory() == null
                    || item.getInTransitOffsetQuantity() == null
                    || expectedCategories.putIfAbsent(lineKey, item.getReceiptCategory()) != null
                    && !Objects.equals(expectedCategories.get(lineKey), item.getReceiptCategory())
                    || expectedOffsets.putIfAbsent(lineKey, item.getInTransitOffsetQuantity()) != null
                    && !sameQuantity(expectedOffsets.get(lineKey), item.getInTransitOffsetQuantity())) {
                return false;
            }
            expectedByLine.merge(lineKey, item.getReceivedQuantity(), BigDecimal::add);
        }
        Set<String> returnedDetails = new HashSet<>();
        Map<String, BigDecimal> returnedByLine = new HashMap<>();
        Map<String, Integer> returnedWarehouseTypes = new HashMap<>();
        for (InboundReceiptConfirmItemRespDto item : response.getItems()) {
            if (item == null || item.getDetailKey() == null || !returnedDetails.add(item.getDetailKey())
                    || item.getLineKey() == null || item.getReceivedQuantity() == null
                    || item.getReceivedQuantity().signum() <= 0 || !Integer.valueOf(1).equals(item.getStatus())
                    || item.getWarehouseType() == null || !expectedByDetail.containsKey(item.getDetailKey())
                    || !Objects.equals(lineByDetail.get(item.getDetailKey()), item.getLineKey())) {
                return false;
            }
            InboundPositionItemDto position = expectedByDetail.get(item.getDetailKey());
            if (!sameQuantity(position.getQuantity(), item.getReceivedQuantity())
                    || !Objects.equals(expectedCategories.get(item.getLineKey()), item.getReceiptCategory())
                    || !sameQuantity(expectedOffsets.get(item.getLineKey()), item.getInTransitOffsetQuantity())
                    || !matchesSystemBatch(position.getSystemBatchNo(), item.getSystemBatchNo())
                    || position.getSystemBatchType() != null
                    && !Objects.equals(position.getSystemBatchType(), item.getSystemBatchType())
                    || !matchesOptionalBatch(position.getExternalBatchNo(), item.getExternalBatchNo())) {
                return false;
            }
            Integer existingWarehouseType = returnedWarehouseTypes.putIfAbsent(item.getLineKey(), item.getWarehouseType());
            if (existingWarehouseType != null && !Objects.equals(existingWarehouseType, item.getWarehouseType())) {
                return false;
            }
            returnedByLine.merge(item.getLineKey(), item.getReceivedQuantity(), BigDecimal::add);
        }
        return returnedDetails.size() == expectedByDetail.size() && sameQuantities(expectedByLine, returnedByLine);
    }

    private boolean validSaleReturnInboundResult(WarehouseOperationReqDto<InboundReceiptConfirmReqDto> request,
                                                 InboundReceiptConfirmRespDto response) {
        if (request.getData().getPositionItems() == null) {
            return false;
        }
        Map<String, BigDecimal> expected = new HashMap<>();
        Map<String, InboundPositionItemDto> positions = new HashMap<>();
        for (InboundPositionItemDto item : request.getData().getPositionItems()) {
            if (item == null || item.getDetailKey() == null || item.getDetailKey().isBlank()
                    || item.getQuantity() == null || item.getQuantity().signum() <= 0
                    || positions.put(item.getDetailKey(), item) != null) {
                return false;
            }
            expected.put(item.getDetailKey(), item.getQuantity());
        }
        Map<String, String> lineByDetail = inboundLineByDetail(request.getData().getExternalBatchItems(), positions.keySet());
        if (lineByDetail == null) {
            return false;
        }
        Map<String, BigDecimal> received = new HashMap<>();
        Map<String, Integer> returnedWarehouseTypes = new HashMap<>();
        for (InboundReceiptConfirmItemRespDto item : response.getItems()) {
            if (item == null || item.getDetailKey() == null || item.getLineKey() == null
                    || item.getReceivedQuantity() == null || item.getReceivedQuantity().signum() <= 0
                    || !Integer.valueOf(SALE_RETURN_RECEIPT_CATEGORY).equals(item.getReceiptCategory())
                    || item.getInTransitOffsetQuantity() == null
                    || item.getInTransitOffsetQuantity().signum() != 0
                    || item.getOriginalOutboundInventoryDetailId() == null
                    || item.getOriginalOutboundInventoryDetailId() <= 0
                    || !Integer.valueOf(1).equals(item.getStatus()) || item.getWarehouseType() == null) {
                return false;
            }
            String baseKey = saleReturnBaseDetailKey(item.getDetailKey());
            if (baseKey == null || !positions.containsKey(baseKey)
                    || !Objects.equals(lineByDetail.get(baseKey), item.getLineKey())) {
                return false;
            }
            InboundPositionItemDto position = positions.get(baseKey);
            if (!matchesSystemBatch(position.getSystemBatchNo(), item.getSystemBatchNo())
                    || position.getSystemBatchType() != null
                    && !Objects.equals(position.getSystemBatchType(), item.getSystemBatchType())
                    || !matchesOptionalBatch(position.getExternalBatchNo(), item.getExternalBatchNo())) {
                return false;
            }
            Integer existingWarehouseType = returnedWarehouseTypes.putIfAbsent(item.getLineKey(), item.getWarehouseType());
            if (existingWarehouseType != null && !Objects.equals(existingWarehouseType, item.getWarehouseType())) {
                return false;
            }
            received.merge(baseKey, item.getReceivedQuantity(), BigDecimal::add);
        }
        if (!received.keySet().equals(expected.keySet())) {
            return false;
        }
        for (Map.Entry<String, BigDecimal> entry : expected.entrySet()) {
            if (!sameQuantity(entry.getValue(), received.get(entry.getKey()))) {
                return false;
            }
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private boolean validInboundSupplementResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<InboundAndSupplementReservationReqDto> request =
                (WarehouseOperationReqDto<InboundAndSupplementReservationReqDto>) parseRequest(
                        WmsActionTypeEnum.INBOUND_AND_SUPPLEMENT_RESERVATION, detail.getRequestPayload());
        InboundAndSupplementReservationRespDto response =
                data instanceof InboundAndSupplementReservationRespDto value
                        ? value : JSON.parseObject(JSON.toJSONString(data), InboundAndSupplementReservationRespDto.class);
        if (request.getData() == null || request.getData().getReceiptItems() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || response.getItems() == null || request.getData().getPositionItems() == null) {
            return false;
        }
        Map<String, InboundPositionItemDto> expectedByDetail = new HashMap<>();
        for (InboundPositionItemDto position : request.getData().getPositionItems()) {
            if (position == null || position.getDetailKey() == null || position.getDetailKey().isBlank()
                    || position.getQuantity() == null || position.getQuantity().signum() <= 0
                    || expectedByDetail.put(position.getDetailKey(), position) != null) {
                return false;
            }
        }
        Map<String, String> lineByDetail = inboundLineByDetail(request.getData().getExternalBatchItems(),
                expectedByDetail.keySet());
        if (lineByDetail == null || response.getItems().size() != expectedByDetail.size()) {
            return false;
        }
        Map<String, BigDecimal> expectedByLine = new HashMap<>();
        Map<String, BigDecimal> expectedOffsets = new HashMap<>();
        Map<String, BigDecimal> expectedSupplements = new HashMap<>();
        Map<String, Integer> expectedCategories = new HashMap<>();
        for (InboundAndSupplementReservationItemDto item : request.getData().getReceiptItems()) {
            String lineKey = item == null || item.getInboundBillProduct() == null
                    ? null : item.getInboundBillProduct().getLineKey();
            if (lineKey == null || lineKey.isBlank() || item.getReceivedQuantity() == null
                    || item.getReceivedQuantity().signum() <= 0 || item.getReceiptCategory() == null
                    || item.getInTransitOffsetQuantity() == null || item.getSupplementReservationQuantity() == null
                    || expectedOffsets.putIfAbsent(lineKey, item.getInTransitOffsetQuantity()) != null
                    && !sameQuantity(expectedOffsets.get(lineKey), item.getInTransitOffsetQuantity())
                    || expectedSupplements.putIfAbsent(lineKey, item.getSupplementReservationQuantity()) != null
                    && !sameQuantity(expectedSupplements.get(lineKey), item.getSupplementReservationQuantity())
                    || expectedCategories.putIfAbsent(lineKey, item.getReceiptCategory()) != null
                    && !Objects.equals(expectedCategories.get(lineKey), item.getReceiptCategory())) {
                return false;
            }
            expectedByLine.merge(lineKey, item.getReceivedQuantity(), BigDecimal::add);
        }
        Set<String> returnedDetails = new HashSet<>();
        Map<String, BigDecimal> returnedByLine = new HashMap<>();
        Map<String, Integer> returnedWarehouseTypes = new HashMap<>();
        for (InboundAndSupplementReservationItemRespDto item : response.getItems()) {
            if (item == null || item.getDetailKey() == null || !returnedDetails.add(item.getDetailKey())
                    || item.getLineKey() == null || item.getReceivedQuantity() == null
                    || item.getReceivedQuantity().signum() <= 0 || !Integer.valueOf(1).equals(item.getStatus())
                    || item.getWarehouseType() == null || !expectedByDetail.containsKey(item.getDetailKey())
                    || !Objects.equals(lineByDetail.get(item.getDetailKey()), item.getLineKey())) {
                return false;
            }
            InboundPositionItemDto position = expectedByDetail.get(item.getDetailKey());
            if (!sameQuantity(position.getQuantity(), item.getReceivedQuantity())
                    || !Objects.equals(expectedCategories.get(item.getLineKey()), item.getReceiptCategory())
                    || !sameQuantity(expectedOffsets.get(item.getLineKey()), item.getInTransitOffsetQuantity())
                    || !sameQuantity(expectedSupplements.get(item.getLineKey()), item.getSupplementReservationQuantity())
                    || !matchesSystemBatch(position.getSystemBatchNo(), item.getSystemBatchNo())
                    || !matchesOptionalBatch(position.getExternalBatchNo(), item.getExternalBatchNo())) {
                return false;
            }
            Integer existingWarehouseType = returnedWarehouseTypes.putIfAbsent(item.getLineKey(), item.getWarehouseType());
            if (existingWarehouseType != null && !Objects.equals(existingWarehouseType, item.getWarehouseType())) {
                return false;
            }
            returnedByLine.merge(item.getLineKey(), item.getReceivedQuantity(), BigDecimal::add);
        }
        return returnedDetails.size() == expectedByDetail.size() && sameQuantities(expectedByLine, returnedByLine);
    }

    private Map<String, String> inboundLineByDetail(List<InboundExternalBatchItemDto> batches,
                                                    Set<String> expectedDetails) {
        if (batches == null) {
            return null;
        }
        Map<String, String> result = new HashMap<>();
        for (InboundExternalBatchItemDto batch : batches) {
            String detailKey = batch == null ? null : batch.getDetailKey();
            String lineKey = batch == null || batch.getInboundBillProduct() == null
                    ? null : batch.getInboundBillProduct().getLineKey();
            if (detailKey == null || detailKey.isBlank() || lineKey == null || lineKey.isBlank()
                    || !expectedDetails.contains(detailKey) || result.put(detailKey, lineKey) != null) {
                return null;
            }
        }
        return result.size() == expectedDetails.size() ? result : null;
    }

    private boolean matchesSystemBatch(String requested, String returned) {
        return returned != null && !returned.isBlank()
                && (requested == null || requested.isBlank() || Objects.equals(requested, returned));
    }

    private boolean matchesOptionalBatch(String requested, String returned) {
        return requested == null || requested.isBlank() ? returned == null || returned.isBlank()
                : Objects.equals(requested, returned);
    }


    /**
     * 去掉销售退货回执行键的 #outbound 原出库支线后缀，还原仓位行键。
     */
    private String saleReturnBaseDetailKey(String detailKey) {
        if (detailKey == null) {
            return null;
        }
        int index = detailKey.indexOf("#outbound:");
        return index < 0 ? detailKey : detailKey.substring(0, index);
    }


    /**
     * 校验冲销入库整单回执，每行冲销量与冻结请求一致且状态为成功。
     */
    @SuppressWarnings("unchecked")
    private boolean validInboundReverseResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<InboundReceiptReverseReqDto> request =
                (WarehouseOperationReqDto<InboundReceiptReverseReqDto>) parseRequest(
                        WmsActionTypeEnum.INBOUND_REVERSE, detail.getRequestPayload());
        InboundReceiptReverseRespDto response = data instanceof InboundReceiptReverseRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), InboundReceiptReverseRespDto.class);
        if (request.getData() == null || request.getData().getReverseItems() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || response.getItems() == null
                || response.getItems().size() != request.getData().getReverseItems().size()) {
            return false;
        }
        Map<String, BigDecimal> expected = new HashMap<>();
        for (InboundReceiptReverseItemDto item : request.getData().getReverseItems()) {
            String lineKey = item == null || item.getInboundBillProduct() == null
                    ? null : item.getInboundBillProduct().getLineKey();
            if (lineKey == null || lineKey.isBlank() || item.getReverseQuantity() == null
                    || item.getReverseQuantity().signum() <= 0
                    || expected.put(lineKey, item.getReverseQuantity()) != null) {
                return false;
            }
        }
        Set<String> returned = new HashSet<>();
        for (InboundReceiptReverseItemRespDto item : response.getItems()) {
            BigDecimal quantity = item == null ? null : expected.get(item.getLineKey());
            if (quantity == null || !returned.add(item.getLineKey())
                    || item.getReversedQuantity() == null
                    || item.getReversedQuantity().compareTo(quantity) != 0
                    || !Objects.equals(item.getStatus(), 1)) {
                return false;
            }
        }
        return returned.size() == expected.size();
    }

    /**
     * 校验在途冲销整单回执，逐行释放量大于零、剩余归零且状态为已关闭。
     */
    @SuppressWarnings("unchecked")
    private boolean validTransitCloseResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<InTransitInventoryCloseReqDto> request =
                (WarehouseOperationReqDto<InTransitInventoryCloseReqDto>) parseRequest(
                        WmsActionTypeEnum.TRANSIT_REVERSE, detail.getRequestPayload());
        InTransitInventoryCloseRespDto response = data instanceof InTransitInventoryCloseRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), InTransitInventoryCloseRespDto.class);
        if (request.getData() == null || request.getData().getCloseItems() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || response.getItems() == null
                || response.getItems().size() != request.getData().getCloseItems().size()) {
            return false;
        }
        Map<String, InTransitInventoryCloseItemDto> expected = new HashMap<>();
        for (InTransitInventoryCloseItemDto item : request.getData().getCloseItems()) {
            String lineKey = item == null || item.getTransitBillProduct() == null
                    ? null : item.getTransitBillProduct().getLineKey();
            if (lineKey == null || lineKey.isBlank() || expected.put(lineKey, item) != null) {
                return false;
            }
        }
        Set<String> returned = new HashSet<>();
        for (InTransitInventoryCloseItemRespDto item : response.getItems()) {
            if (item == null || !expected.containsKey(item.getLineKey()) || !returned.add(item.getLineKey())
                    || item.getReleasedQuantity() == null
                    || item.getReleasedQuantity().signum() <= 0
                    || item.getRemainingQuantity() == null
                    || item.getRemainingQuantity().signum() != 0
                    || !Integer.valueOf(3).equals(item.getStatus())) {
                return false;
            }
        }
        return returned.size() == expected.size();
    }

    /**
     * 校验门禁准备整单回执，受保护行与冻结请求逐行一致。
     */
    @SuppressWarnings("unchecked")
    private boolean validGuardPrepareResult(SagaStep detail, Object data) {
        WarehouseOperationReqDto<OperationGuardPrepareReqDto> request =
                (WarehouseOperationReqDto<OperationGuardPrepareReqDto>) parseRequest(
                        WmsActionTypeEnum.GUARD_PREPARE, detail.getRequestPayload());
        OperationGuardPrepareRespDto response = data instanceof OperationGuardPrepareRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(data), OperationGuardPrepareRespDto.class);
        if (request.getData() == null || request.getData().getProducts() == null || response == null
                || !Objects.equals(detail.getOperationId(), response.getOperationId())
                || response.getItems() == null) {
            return false;
        }
        Map<String, BigDecimal> expected = new HashMap<>();
        for (OperationGuardPrepareItemDto item : request.getData().getProducts()) {
            String lineKey = item == null || item.getProtectedBillProduct() == null
                    ? null : item.getProtectedBillProduct().getLineKey();
            if (lineKey == null || lineKey.isBlank() || item.getGuardedQuantity() == null
                    || item.getGuardedQuantity().signum() <= 0
                    || expected.put(lineKey, item.getGuardedQuantity()) != null) {
                return false;
            }
        }
        Set<String> returned = new HashSet<>();
        for (OperationGuardPrepareItemRespDto item : response.getItems()) {
            BigDecimal quantity = item == null ? null : expected.get(item.getLineKey());
            if (quantity == null || !returned.add(item.getLineKey())
                    || item.getGuardedQuantity() == null
                    || item.getGuardedQuantity().compareTo(quantity) != 0) {
                return false;
            }
        }
        return returned.size() == expected.size();
    }

    /**
     * 校验门禁提交/取消整单回执；释放量随保护期内消费变化，只校验操作号与行覆盖。
     */
    private boolean validGuardEndResult(SagaStep detail, Object data) {
        if (!Objects.equals(detail.getOperationId(),
                data instanceof OperationGuardCommitRespDto commit ? commit.getOperationId()
                        : data instanceof OperationGuardCancelRespDto cancel ? cancel.getOperationId() : null)) {
            return false;
        }
        return true;
    }

    /**
     * 逐行比对回执行键集合与数量是否与冻结请求完全一致。
     */
    private <R> boolean matchesLineQuantities(Map<String, BigDecimal> expected, List<R> items,
                                              Function<R, String> keyGetter, Function<R, BigDecimal> quantityGetter) {
        Set<String> returned = new HashSet<>();
        for (R item : items) {
            String lineKey = item == null ? null : keyGetter.apply(item);
            BigDecimal quantity = lineKey == null ? null : expected.get(lineKey);
            if (quantity == null || !returned.add(lineKey)
                    || quantityGetter.apply(item) == null
                    || quantityGetter.apply(item).compareTo(quantity) != 0) {
                return false;
            }
        }
        return returned.size() == expected.size();
    }

    private boolean putExpected(Map<String, BigDecimal> quantities, String key, BigDecimal quantity) {
        return key != null && !key.isBlank() && quantity != null && quantity.signum() > 0
                && quantities.putIfAbsent(key, quantity) == null;
    }

    private boolean putActual(Map<String, BigDecimal> quantities, String key, BigDecimal quantity) {
        return key != null && !key.isBlank() && quantity != null && quantity.signum() > 0
                && quantities.putIfAbsent(key, quantity) == null;
    }

    private boolean sameQuantities(Map<String, BigDecimal> expected, Map<String, BigDecimal> actual) {
        return expected.size() == actual.size() && expected.entrySet().stream()
                .allMatch(entry -> actual.get(entry.getKey()) != null
                        && actual.get(entry.getKey()).compareTo(entry.getValue()) == 0);
    }

    private boolean sameQuantity(BigDecimal expected, BigDecimal actual) {
        return expected != null && actual != null && actual.compareTo(expected) == 0;
    }

    private <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }

    private RemoteStepResult pendingOf(SagaStep detail, RuntimeException exception) {
        String message = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
        log.warn("WMS Saga 写调用结果未知，等待恢复任务同ID重发，operationId={}，reason={}",
                detail.getOperationId(), message);
        return RemoteStepResult.pending("WMS_RESULT_UNKNOWN", message);
    }

    /**
     * 从落库报文反序列化完整 WMS 请求。
     *
     * <p>先按原始类型解析公共字段（effectiveAt 等强类型由字段类型保证），
     * data 以 JSONObject 承载后再转动作专用类型，避免泛型 TypeReference 匿名类。</p>
     */
    private WarehouseOperationReqDto<?> parseRequest(WmsActionTypeEnum action, String payload) {
        WarehouseOperationReqDto<JSONObject> parsed = JSON.parseObject(payload, WarehouseOperationReqDto.class);
        WarehouseOperationReqDto<Object> request = new WarehouseOperationReqDto<>();
        request.setOperationId(parsed.getOperationId());
        request.setOrgId(parsed.getOrgId());
        request.setEffectiveAt(parsed.getEffectiveAt());
        if (parsed.getData() != null) {
            request.setData(parsed.getData().toJavaObject(dataClass(action)));
        }
        return request;
    }

    /**
     * 动作类型对应 WMS 请求数据类型，适配器每接入一个动作补充一处映射。
     */
    private Class<?> dataClass(WmsActionTypeEnum action) {
        return switch (action) {
            case ALLOCATE -> AllocationSaveReqDto.class;
            case PICK -> PickConfirmReqDto.class;
            case OUTBOUND -> ShipmentConfirmReqDto.class;
            case SUPPLY_RETURN_RESERVE_BATCH_ALLOCATE -> ReserveAndBatchAllocateReqDto.class;
            case PICK_AND_OUTBOUND -> PickAndOutboundConfirmReqDto.class;
            case RESERVE_ALLOCATE_PICK_AND_OUTBOUND -> ReserveAllocatePickAndOutboundReqDto.class;
            case RESERVE_AND_DETAIL_ALLOCATE -> ReserveAndDetailAllocateReqDto.class;
            case RESERVE_AND_ALLOCATE -> ReserveAndAllocateReqDto.class;
            case DIRECT_ALLOCATE_PICK_AND_OUTBOUND -> DirectAllocatePickAndOutboundReqDto.class;
            case SALES_INVENTORY_REVOKE -> SalesInventoryRevokeReqDto.class;
            case ALLOCATION_CANCEL -> AllocationCancelReqDto.class;
            case PICK_CANCEL -> PickCancelReqDto.class;
            case SHIPMENT_REVERSE -> ShipmentReverseReqDto.class;
            case RESERVATION_RELEASE -> ReservationReleaseReqDto.class;
            case RESERVE -> ReservationCreateReqDto.class;
            case SALES_INVENTORY_COMMITMENT_ADJUST -> SalesInventoryCommitmentAdjustReqDto.class;
            case INBOUND -> InboundReceiptConfirmReqDto.class;
            case INBOUND_REVERSE -> InboundReceiptReverseReqDto.class;
            case INBOUND_AND_SUPPLEMENT_RESERVATION -> InboundAndSupplementReservationReqDto.class;
            case GUARD_PREPARE -> OperationGuardPrepareReqDto.class;
            case GUARD_COMMIT -> OperationGuardCommitReqDto.class;
            case GUARD_CANCEL -> OperationGuardCancelReqDto.class;
            case COST_SYNC -> CostResultSyncReqDto.class;
            case TRANSIT -> InTransitInventoryCreateReqDto.class;
            case ADJUST_TRANSIT -> InTransitInventoryAdjustReqDto.class;
            case TRANSIT_REVERSE -> InTransitInventoryCloseReqDto.class;
            case SKU_MODIFIED -> SkuBatchSyncReqDto.class;
            case WAREHOUSE_SYNC -> WarehouseBatchSyncReqDto.class;
            case WAREHOUSE_STATUS_SYNC -> WarehouseBatchStatusSyncReqDto.class;
            case WAREHOUSE_DELETE_SYNC -> WarehouseBatchDeleteReqDto.class;
            case POSITION_SYNC -> PositionBatchSyncReqDto.class;
            case POSITION_STATUS_SYNC -> PositionBatchStatusSyncReqDto.class;
            case POSITION_DELETE_SYNC -> PositionBatchDeleteReqDto.class;
        };
    }
}
