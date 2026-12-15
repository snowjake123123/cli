package com.huake.erp.business.service.wms.common;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.product.service.wms.InventorySkuSnapshotAssembler;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaExecutor;
import com.huake.erp.saga.SagaRegisterCommand;
import com.huake.erp.saga.SagaStepCommand;
import com.huake.erp.saga.SagaTransactionSupport;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaCompensationPolicyEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import com.huake.erp.saga.enums.SagaInstanceStatusEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.InventorySkuSnapshotItemDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckRespDto;
import com.huake.erp.wms.api.dto.ReserveAndAllocateReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * 生产、委外辅料占用分配的 Saga 登记服务。
 *
 * <p>提交审核事务内登记占用并分配（动作 24），驳回或取消提交事务内登记
 * 取消分配（动作 6）-> 释放占用（动作 1）串行派发组。报文、操作号与生效时间
 * 均取自单据业务时间（提交/驳回事务内写入）并随登记一次固化，同一事件重复
 * 登记报文摘要一致可幂等复用，提交后由 Saga 底座派发，失败按原报文重试；
 * 辅料占用无 ERP 完成回写，派发组仅含远程步骤。登记占用前先按同口径同步
 * 预检 WMS 可占用量，不足则抛错回滚提交事务，避免占用异步明确失败后才在
 * 领料等下游环节以“无占用库存”暴露。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class MaterialReservationSagaService {

    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaExecutor dispatchExecutor;
    @Resource
    private MaterialReservationRemoteSupport materialReservationRemoteSupport;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private InventorySkuSnapshotAssembler inventorySkuSnapshotAssembler;

    /**
     * 在提交审核事务内登记占用并分配 Saga（动作 24）。
     *
     * <p>占用已存在活动 Saga（上次释放未终态）时稳定阻断提交，先完成释放再重新占用，
     * 避免新占用与在途释放互相覆盖。登记前先同步预检 WMS 可占用量，任一行组织维度
     * 不足即抛错回滚提交事务（预检不产生任何库存事实，重复调用无副作用）。</p>
     *
     * @param bill 占用单据身份
     * @param lines 占用产品行
     * @param operationPrefix 操作号前缀（按单据域区分）
     */
    public void registerReserveAndAllocate(MaterialReservationRemoteSupport.MaterialReservationBill bill,
                                           List<MaterialReservationRemoteSupport.MaterialReservationLine> lines,
                                           String operationPrefix) {
        log.debug("开始登记辅料占用，billType={}，billId={}，lineCount={}",
                bill.billType(), bill.billId(), lines.size());
        // 1. 校验空行和活动 Saga，避免同一单据的占用、释放链路交叉执行。
        if (lines.isEmpty()) {
            return;
        }
        if (sagaService.existsActiveSaga(bill.billType(), bill.billId())) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
        LocalDateTime effectiveAt = requireEventTime(bill, "登记占用并分配 Saga");
        // 2. 一次组装并冻结 SKU 快照，预检和动作 24 复用同一份主数据报文。
        List<InventorySkuSnapshotItemDto> skuSnapshotItems = inventorySkuSnapshotAssembler.assemble(bill.orgId(),
                lines.stream().map(MaterialReservationRemoteSupport.MaterialReservationLine::skuPdId).toList());
        // 3. 占用登记前同步预检可占用量：报文与动作 24 同口径（标准仓、库存备货、行级目标量），
        // WMS 按占用业务键扣除本单当前已占量，驳回重提不会被自身存量占用误判为不足
        ReservableQuantityCheckRespDto reservableCheck = wmsInvRemoteQueryService.checkReservableQuantity(
                materialReservationRemoteSupport.buildReservableQuantityCheckRequest(bill, lines, skuSnapshotItems));
        boolean quantityNotEnough = reservableCheck.getItems().stream()
                .anyMatch(item -> !Boolean.TRUE.equals(item.getOrganizationEnough()));
        if (quantityNotEnough) {
            log.warn("辅料占用预检不通过，物料可用库存不足，billType={}，billId={}，billCode={}",
                    bill.billType(), bill.billId(), bill.billCode());
            throw new ServiceException(BusinessCenterErrorCode.BIZ_MATERIAL_RESERVABLE_QUANTITY_NOT_ENOUGH);
        }
        // 4. 操作号与生效时间同取单据业务时间：同一事件重复登记报文摘要一致可幂等复用，
        // 驳回后重新提交业务时间已刷新，自然生成新事件操作号
        WarehouseOperationReqDto<ReserveAndAllocateReqDto> request =
                materialReservationRemoteSupport.buildReserveAndAllocateRequest(bill, lines, skuSnapshotItems,
                        operationPrefix + "-RA-" + bill.billId() + "-" + millis(effectiveAt), effectiveAt);
        register(bill, SagaBusinessEventTypeEnum.ALLOCATE.getEventType(),
                List.of(remoteStep(1, WmsActionTypeEnum.RESERVE_AND_ALLOCATE, null, request)));
    }

    /**
     * 在驳回或取消提交事务内登记取消分配并释放占用 Saga（动作 6 -> 动作 1 串行）。
     *
     * <p>重复驳回按"单据 + REVOKE 事件"幂等跳过；占用 Saga 未终态时稳定阻断，
     * 先完成占用再释放，避免释放尚未建立的占用分配；最近一次占用已明确失败终态关闭时
     * WMS 无占用事实，直接跳过释放登记。释放链路失败不配置业务收尾，
     * 保留修复闸门直至 WMS 占用实际释放完成。</p>
     *
     * @param bill 占用单据身份
     * @param lines 占用产品行
     * @param operationPrefix 操作号前缀（按单据域区分）
     */
    public void registerCancelAndRelease(MaterialReservationRemoteSupport.MaterialReservationBill bill,
                                         List<MaterialReservationRemoteSupport.MaterialReservationLine> lines,
                                         String operationPrefix) {
        if (lines.isEmpty()) {
            return;
        }
        if (isRevokeActive(bill)) {
            log.info("辅料释放已存在活动 Saga，幂等跳过登记，billType={}，billId={}",
                    bill.billType(), bill.billId());
            return;
        }
        if (sagaService.existsActiveSaga(bill.billType(), bill.billId())) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
        if (isLastAllocateFailed(bill)) {
            // 最近一次占用已明确失败终态关闭，WMS 无占用事实，无需对不存在的占用发起取消分配
            log.info("最近一次占用 Saga 已明确失败关闭，跳过释放登记，billType={}，billId={}",
                    bill.billType(), bill.billId());
            return;
        }
        LocalDateTime effectiveAt = requireEventTime(bill, "登记释放占用 Saga");
        List<SagaStepCommand> steps = new ArrayList<>();
        steps.add(remoteStep(1, WmsActionTypeEnum.ALLOCATION_CANCEL, null,
                materialReservationRemoteSupport.buildAllocationCancelRequest(bill, lines,
                        operationPrefix + "-CA-" + bill.billId() + "-" + millis(effectiveAt), effectiveAt)));
        steps.add(remoteStep(2, WmsActionTypeEnum.RESERVATION_RELEASE, 1,
                materialReservationRemoteSupport.buildReservationReleaseRequest(bill, lines,
                        operationPrefix + "-RL-" + bill.billId() + "-" + millis(effectiveAt), effectiveAt)));
        register(bill, SagaBusinessEventTypeEnum.REVOKE.getEventType(), steps);
    }

    /**
     * 登记并注册提交后派发；登记与业务事务同生共死，回滚时不产生无主 WMS 调用。
     */
    private void register(MaterialReservationRemoteSupport.MaterialReservationBill bill, String eventType,
                          List<SagaStepCommand> steps) {
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(eventType);
        command.setBusinessType(bill.billType());
        command.setBusinessId(bill.billId());
        command.setRootBusinessId(bill.billId());
        command.setBusinessCode(bill.billCode());
        command.setSteps(steps);
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("辅料占用 Saga 已登记，sagaId={}，eventType={}，billType={}，billId={}",
                saga.getId(), eventType, bill.billType(), bill.billId());
    }

    /**
     * 构造远程步骤公共字段：占用与释放均按不可逆库存事实等级重试，不自动补偿。
     */
    private SagaStepCommand remoteStep(int stepNo, WmsActionTypeEnum action, Integer dependsOnStepNo,
                                       WarehouseOperationReqDto<?> request) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepNo);
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        step.setFactLevel(SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue());
        step.setDependsOnStepNo(dependsOnStepNo);
        step.setExecutorKey(WmsSagaRouteEnum.ACTION.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        // 占用被明确拒绝时 ERP 未产生占用事实，终态关闭并释放门禁键，单据可驳回重提；
        // 释放链路动作 6/1 失败时本地已回退而 WMS 占用仍在，不配置收尾、保留修复态直至释放成功
        if (action == WmsActionTypeEnum.RESERVE_AND_ALLOCATE) {
            step.setFailureHandlerKey(MaterialReservationFailureSagaHandler.HANDLER_KEY);
        }
        step.setActionType(action.getActionType());
        step.setRequest(request);
        return step;
    }

    /**
     * 校验并返回事件冻结时间：与提交/驳回事件同取单据业务时间（事务内写入），
     * 同一事件重复登记报文摘要一致才能幂等复用。
     *
     * <p>业务时间缺失属于数据完整性异常，直接拒绝登记并回滚业务事务；
     * 用当前时间兜底会破坏报文摘要的幂等复用，不允许。</p>
     *
     * @param bill 占用单据身份
     * @param action 登记动作描述（用于日志定位）
     * @return 事件冻结时间
     */
    private LocalDateTime requireEventTime(MaterialReservationRemoteSupport.MaterialReservationBill bill,
                                           String action) {
        if (bill.eventTime() == null) {
            log.error("辅料单据业务时间为空，拒绝{}，billType={}，billId={}", action, bill.billType(), bill.billId());
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, bill.billCode());
        }
        return bill.eventTime();
    }

    /**
     * 操作号事件毫秒后缀：与生效时间同源，同一事件重复登记生成相同操作号与报文摘要。
     *
     * @param eventTime 事件冻结时间
     * @return 事件毫秒值
     */
    private long millis(LocalDateTime eventTime) {
        return eventTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    /**
     * 按"单据 + REVOKE 事件"精确判断活动释放 Saga，不误判占用链路。
     */
    private boolean isRevokeActive(MaterialReservationRemoteSupport.MaterialReservationBill bill) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        long count = sagaService.count(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, bill.billType())
                .eq(SagaInstance::getBusinessId, bill.billId())
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.REVOKE.getEventType())
                .eq(SagaInstance::getOrgId, user.getOrgId())
                .isNotNull(SagaInstance::getActiveBusinessKey));
        return count > 0;
    }

    /**
     * 判断最近一次占用 Saga 是否以明确失败终态关闭。
     *
     * <p>占用（动作 24）被 WMS 明确拒绝时 Saga 已终态关闭且 WMS 无任何占用事实，
     * 此时驳回或取消提交无需再派发释放链路，避免对不存在的占用发起必然稳定失败的取消分配。</p>
     */
    private boolean isLastAllocateFailed(MaterialReservationRemoteSupport.MaterialReservationBill bill) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        SagaInstance last = sagaService.getOne(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, bill.billType())
                .eq(SagaInstance::getBusinessId, bill.billId())
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.ALLOCATE.getEventType())
                .eq(SagaInstance::getOrgId, user.getOrgId())
                .orderByDesc(SagaInstance::getId)
                .last("limit 1"));
        return last != null && SagaInstanceStatusEnum.FAILED.getValue().equals(last.getSagaStatus());
    }
}
