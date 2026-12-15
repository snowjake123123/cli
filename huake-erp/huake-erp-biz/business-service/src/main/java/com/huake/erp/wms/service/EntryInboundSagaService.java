package com.huake.erp.wms.service;

import org.springframework.transaction.annotation.Transactional;
import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaExecutor;
import com.huake.erp.saga.SagaRegisterCommand;
import com.huake.erp.saga.SagaStepCommand;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.SagaTransactionSupport;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaCompensationPolicyEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import com.huake.erp.saga.enums.SagaStepPhaseEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.InboundBillProductInfoDto;
import com.huake.erp.wms.api.dto.InboundReceiptReverseItemDto;
import com.huake.erp.wms.api.dto.OperationGuardPrepareItemDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import com.huake.erp.wms.service.wms.WmsEntryRemoteService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 入库单确认与冲销的 Saga 登记服务。
 *
 * <p>审核确认（动作 3/36）以及作废链路（动作 18 -> 动作 4 -> 动作 19）
 * 的请求均在 ERP 本地事务内冻结并登记，提交后由 Saga 底座派发。动作 4 明确拒绝且
 * 尚未形成库存事实时，通过动作 20 显式补偿释放动作 18 锁量；结果未知只查询原动作，
 * 不得释放可能已被冲销消费的保护。</p>
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class EntryInboundSagaService {

    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;

    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaExecutor dispatchExecutor;
    @Resource
    private WmsEntryRemoteService entryRemoteService;
    @Resource
    private SagaStepService sagaStepService;
    @Resource
    private EntryConfirmFactService entryConfirmFactService;

    /**
     * 在入库单审核事务内登记确认 Saga：确认入库（动作 3/36）-> ERP 完成处理器。
     *
     * <p>确认入库是不可逆库存事实，成功后禁止自动补偿；失败只按原操作号重试或转修复。
     * 完成处理器的业务上下文在登记时冻结，不依赖审核事务外的可变单据状态。</p>
     *
     * @param command ERP 入库请求
     * @param finishHandlerKey ERP 完成处理器路由键
     * @param finishHandlerPayload 完成处理器冻结上下文
     */
    @Transactional(rollbackFor = Exception.class)
    public void registerConfirm(WmsEntryRemoteService.EntryInboundCommand command,
                                String finishHandlerKey, String finishHandlerPayload) {
        saleQuantityGate.holdEntries(command.entryBillType(), List.of(command.entryBase().getEntryId()));

        WmsEntryBase base = command.entryBase();
        WmsEntryRemoteService.EntryConfirmOperation operation = entryRemoteService.prepareConfirm(command);
        registerPreparedConfirm(operation.action(), operation.request(), command.entryBillType(),
                base.getEntryId(), base.getBillCode(), finishHandlerKey, finishHandlerPayload);
    }

    /**
     * 登记已由业务方组装冻结的确认 Saga：确认入库 -> ERP 完成处理器。
     *
     * <p>供不入库单共用登记服务、但请求形状独立的单据（如销售退货入库）使用；
     * 步骤语义与 {@link #registerConfirm} 完全一致。</p>
     *
     * @param action 冻结的确认动作类型
     * @param request 已组装的确认请求
     * @param entryBillType 入库单业务类型
     * @param entryId 入库单 ID
     * @param billCode 入库单编码
     * @param finishHandlerKey ERP 完成处理器路由键
     * @param finishHandlerPayload 完成处理器冻结上下文
     */
    @Transactional(rollbackFor = Exception.class)
    public void registerPreparedConfirm(WmsActionTypeEnum action, WarehouseOperationReqDto<?> request,
                                        Integer entryBillType, Long entryId, String billCode,
                                        String finishHandlerKey, String finishHandlerPayload) {
        if (isConfirmActive(entryBillType, entryId)) {
            log.info("入库确认已存在活动 Saga，幂等跳过登记，entryId={}", entryId);
            return;
        }
        if (isRevokeActive(entryBillType, entryId)) {
            // 同一入库单的冲销任务尚未结束（包括失败待修复），不能同时确认入库，也不能将冲销任务误当成已登记的确认任务。
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
        SagaStepCommand confirmStep = remoteStep(1, action, null, request);
        // WMS明确拒绝确认入库时，结束该失败任务并解除后续操作限制；入库单保持执行中，可撤回后重新审批。
        confirmStep.setFailureHandlerKey(EntryInboundFailureSagaHandler.HANDLER_KEY);
        SagaStepCommand finishStep = localStep(2, 1, finishHandlerKey, finishHandlerPayload);
        SagaRegisterCommand registerCommand = new SagaRegisterCommand();
        registerCommand.setBusinessEventType(SagaBusinessEventTypeEnum.SUBMIT.getEventType());
        registerCommand.setBusinessType(entryBillType);
        registerCommand.setBusinessId(entryId);
        registerCommand.setRootBusinessId(entryId);
        registerCommand.setBusinessCode(billCode);
        registerCommand.setBusinessMutexKey(inboundMutexKey(entryBillType, entryId));
        registerCommand.setSteps(List.of(confirmStep, finishStep));
        SagaInstance saga = sagaService.register(registerCommand);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("入库确认 Saga 已登记，sagaId={}，entryId={}，action={}，operationId={}",
                saga.getId(), entryId, action.getActionType(), request.getOperationId());
    }

    /**
     * 在入库单作废事务中登记冲销任务：准备库存操作保护（动作18）→冲销入库（动作4）→确认保护结束（动作19）→更新ERP单据。
     * 动作18临时锁定库存；动作4被明确拒绝时，调用动作20取消保护。动作4结果未知时先查询原操作结果，不取消保护。
     * 动作4成功后，后续步骤失败时保留任务，等待修复并继续处理。保护和冲销请求使用最近一次成功确认入库时保存的实收明细；没有确认请求的历史单据使用原产品行。
     *
     * @param reverseCommand 入库冲销命令
     * @param guardCommand 准备、确认结束或取消库存操作保护使用的单据信息
     * @param finishContext 更新ERP入库单时使用的单据及原请求信息
     * @param finishHandlerKey 更新ERP入库单所用处理器的标识
     * @return 本次新登记或已有的入库冲销任务ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long registerReverse(WmsEntryRemoteService.EntryReverseCommand reverseCommand,
                                WmsEntryRemoteService.EntryGuardCommand guardCommand,
                                EntrySagaContext finishContext, String finishHandlerKey) {
        return registerReverse(reverseCommand, guardCommand, finishContext, finishHandlerKey, List.of());
    }

    /**
     * 在入库单作废事务中登记冲销任务，必要时先等待同一事务登记的出运撤销任务完成。
     * 销售订单作废时会同时登记出运撤销和入库冲销；若入库冲销先执行，尚未释放的出运分配数量会导致库存操作保护（动作18）被拒绝。
     * 传入前置任务ID后，先等这些出运撤销任务全部完成，再准备库存操作保护。没有前置任务时，按原顺序执行入库冲销。
     *
     * @param reverseCommand 入库冲销命令
     * @param guardCommand 准备、确认结束或取消库存操作保护使用的单据信息
     * @param finishContext 更新ERP入库单时使用的单据及原请求信息
     * @param finishHandlerKey 更新ERP入库单所用处理器的标识
     * @param waitForSagaIds 需先完成的前置出运撤销 Saga ID 集合；为空表示无前置
     * @return 本次新登记或已有的入库冲销任务ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long registerReverse(WmsEntryRemoteService.EntryReverseCommand reverseCommand,
                                WmsEntryRemoteService.EntryGuardCommand guardCommand,
                                EntrySagaContext finishContext, String finishHandlerKey,
                                Collection<Long> waitForSagaIds) {
        WmsEntryBase base = reverseCommand.entryBase();
        // 冻结实收行同时驱动 Guard 与冲销两份报文：超量拆分行的合成行身份只在确认冻结报文中，
        // 任一报文按单据行组装都会让 WMS 按行 ID 匹配实收时恒缺超量段（TX-144）
        List<EntryConfirmFactService.FrozenEntryLine> frozenLines = entryConfirmFactService.latestConfirmedLines(
                base.getOrgId(), reverseCommand.entryBillType(), base.getEntryId());
        WarehouseOperationReqDto<?> guardPrepareRequest = entryRemoteService.prepareGuardRequest(
                guardCommand.withFrozenGuardItems(frozenGuardItems(frozenLines)));
        base.setWmsGuardPrepareOperationId(guardPrepareRequest.getOperationId());
        WarehouseOperationReqDto<?> reverseRequest = entryRemoteService.prepareReverse(
                reverseCommand.withFrozenReverseItems(frozenReverseItems(frozenLines)));
        WarehouseOperationReqDto<?> guardCommitRequest = entryRemoteService.prepareGuardCommit(guardCommand);
        WarehouseOperationReqDto<?> guardCancelRequest = entryRemoteService.prepareGuardCancel(guardCommand);
        return registerPreparedReverse(guardPrepareRequest, reverseRequest, guardCommitRequest, guardCancelRequest,
                finishContext, finishHandlerKey, waitForSagaIds);
    }

    /**
     * 用最近一次已完结确认 Saga 的冻结实收行组装冲销行。
     *
     * <p>确认时超量部分拆为合成行 ID 的普通实收行，其行身份只在冻结报文中；
     * 冲销必须按冻结行冲销，否则 WMS 按行 ID 找不到原实收。无冻结记录的历史单据
     * 返回 null，由适配层按单据行组装（与原行为一致）。</p>
     *
     * @param lines 确认冻结实收行；无冻结记录时 null
     * @return 冻结实收行冲销项；无冻结记录时 null
     */
    private List<InboundReceiptReverseItemDto> frozenReverseItems(List<EntryConfirmFactService.FrozenEntryLine> lines) {
        if (lines == null) {
            return null;
        }
        List<InboundReceiptReverseItemDto> items = new ArrayList<>();
        for (EntryConfirmFactService.FrozenEntryLine line : lines) {
            if (line.receivedQuantity() == null || line.receivedQuantity().signum() <= 0) {
                continue;
            }
            InboundReceiptReverseItemDto item = new InboundReceiptReverseItemDto();
            InboundBillProductInfoDto inboundLine = new InboundBillProductInfoDto();
            inboundLine.setInboundBillPdId(line.lineId());
            inboundLine.setLineKey(line.lineKey());
            item.setInboundBillProduct(inboundLine);
            if (line.sourceLineId() != null) {
                SourceBillProductInfoDto sourceLine = new SourceBillProductInfoDto();
                sourceLine.setSourceBillPdId(line.sourceLineId());
                sourceLine.setLineKey(line.lineKey());
                item.setSourceBillProduct(sourceLine);
            }
            item.setPdId(line.pdId());
            item.setSkuPdId(line.skuPdId());
            item.setReverseQuantity(line.receivedQuantity());
            items.add(item);
        }
        return items.isEmpty() ? null : items;
    }

    /**
     * 用最近一次已完结确认 Saga 的冻结实收行组装保护行（动作 18）。
     *
     * <p>WMS 按入库实收行 ID 匹配可保护数量，超量合成行与计划内行必须各自成行、
     * 各带分段实收量，否则单行总量报文恒缺超量段，动作 18 稳定拒绝库存不足（TX-144）。
     * 无冻结记录的历史单据返回 null，由报文组装层回退单据产品行。</p>
     *
     * @param lines 确认冻结实收行；无冻结记录时 null
     * @return 冻结实收行保护项；无冻结记录时 null
     */
    private List<OperationGuardPrepareItemDto> frozenGuardItems(List<EntryConfirmFactService.FrozenEntryLine> lines) {
        if (lines == null) {
            return null;
        }
        List<OperationGuardPrepareItemDto> items = new ArrayList<>();
        for (EntryConfirmFactService.FrozenEntryLine line : lines) {
            if (line.receivedQuantity() == null || line.receivedQuantity().signum() <= 0) {
                continue;
            }
            OperationGuardPrepareItemDto item = new OperationGuardPrepareItemDto();
            SourceBillProductInfoDto protectedLine = new SourceBillProductInfoDto();
            protectedLine.setSourceBillPdId(line.lineId());
            protectedLine.setLineKey(line.lineKey());
            item.setProtectedBillProduct(protectedLine);
            item.setPdId(line.pdId());
            item.setSkuPdId(line.skuPdId());
            item.setGuardedQuantity(line.receivedQuantity());
            items.add(item);
        }
        return items.isEmpty() ? null : items;
    }

    /**
     * 按调用方组装的请求登记入库冲销任务：准备库存操作保护→冲销入库→确认保护结束→更新ERP单据。
     * 冲销被明确拒绝时，调用动作20取消此前准备的保护。
     *
     * @param guardPrepareRequest 已组装的保护准备请求
     * @param reverseRequest 已组装的冲销请求
     * @param guardCommitRequest 已组装的确认保护结束请求
     * @param guardCancelRequest 已组装的取消保护请求
     * @param finishContext 更新ERP入库单时使用的单据及原请求信息
     * @param finishHandlerKey 更新ERP入库单所用处理器的标识
     * @return 本次新登记或已有的入库冲销任务ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long registerPreparedReverse(WarehouseOperationReqDto<?> guardPrepareRequest,
                                        WarehouseOperationReqDto<?> reverseRequest,
                                        WarehouseOperationReqDto<?> guardCommitRequest,
                                        WarehouseOperationReqDto<?> guardCancelRequest,
                                        EntrySagaContext finishContext, String finishHandlerKey) {
        return registerPreparedReverse(guardPrepareRequest, reverseRequest, guardCommitRequest, guardCancelRequest,
                finishContext, finishHandlerKey, List.of());
    }

    /**
     * 按调用方组装的请求登记入库冲销任务：等待出运撤销→准备库存操作保护→冲销入库→确认保护结束→更新ERP单据。
     * 前置出运撤销未全部完成时，等待步骤只定时查询任务状态，不向WMS发送请求。
     * 等待步骤需要配置一个不做实际操作的补偿步骤，否则后续冲销被拒绝时，任务框架无法继续执行动作20，释放动作18临时锁定的库存。
     *
     * @param guardPrepareRequest 已组装的保护准备请求
     * @param reverseRequest 已组装的冲销请求
     * @param guardCommitRequest 已组装的确认保护结束请求
     * @param guardCancelRequest 已组装的取消保护请求
     * @param finishContext 更新ERP入库单时使用的单据及原请求信息
     * @param finishHandlerKey 更新ERP入库单所用处理器的标识
     * @param waitForSagaIds 需先完成的前置出运撤销 Saga ID 集合；为空表示无前置
     * @return 本次新登记的任务ID；已有未结束冲销任务时返回原任务ID，供后续任务等待
     */
    @Transactional(rollbackFor = Exception.class)
    public Long registerPreparedReverse(WarehouseOperationReqDto<?> guardPrepareRequest,
                                        WarehouseOperationReqDto<?> reverseRequest,
                                        WarehouseOperationReqDto<?> guardCommitRequest,
                                        WarehouseOperationReqDto<?> guardCancelRequest,
                                        EntrySagaContext finishContext, String finishHandlerKey,
                                        Collection<Long> waitForSagaIds) {
        Integer entryBillType = finishContext.getEntryBillType();
        Long entryId = finishContext.getEntryId();
        saleQuantityGate.holdEntries(entryBillType, List.of(entryId));
        Long activeRevokeSagaId = activeRevokeSagaId(entryBillType, entryId);
        if (activeRevokeSagaId != null) {
            log.info("入库冲销已存在活动 Saga，幂等跳过登记，entryId={}，activeSagaId={}", entryId, activeRevokeSagaId);
            return activeRevokeSagaId;
        }
        // 兼容部署前按事件生成活动键的旧 SUBMIT 实例；显式预检覆盖新旧版本并发窗口
        if (isConfirmActive(entryBillType, entryId)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
        List<SagaStepCommand> steps = new ArrayList<>();
        // 正向步骤号必须从 1 连续，有前置时只能整体后移一位；无前置保持今日五步原结构
        boolean waitReverse = CollUtil.isNotEmpty(waitForSagaIds);
        int guardStepNo = waitReverse ? 2 : 1;
        int reverseStepNo = guardStepNo + 1;
        int commitStepNo = guardStepNo + 2;
        int finishStepNo = guardStepNo + 3;
        if (waitReverse) {
            steps.add(reverseWaitStep(1, waitForSagaIds));
        }
        steps.add(remoteStep(guardStepNo, WmsActionTypeEnum.GUARD_PREPARE,
                waitReverse ? 1 : null, guardPrepareRequest));
        SagaStepCommand reverseStep = remoteStep(reverseStepNo, WmsActionTypeEnum.INBOUND_REVERSE,
                guardStepNo, reverseRequest);
        reverseStep.setFailurePolicy(SagaCompensationPolicyEnum.AUTO_COMPENSATE.getValue());
        steps.add(reverseStep);
        steps.add(remoteStep(commitStepNo, WmsActionTypeEnum.GUARD_COMMIT, reverseStepNo, guardCommitRequest));
        steps.add(localStep(finishStepNo, commitStepNo, finishHandlerKey, JSON.toJSONString(finishContext)));
        steps.add(guardCancelCompensation(guardCancelRequest, guardStepNo));
        if (waitReverse) {
            steps.add(waitReleaseCompensation(1));
        }
        SagaRegisterCommand registerCommand = new SagaRegisterCommand();
        registerCommand.setBusinessEventType(SagaBusinessEventTypeEnum.REVOKE.getEventType());
        registerCommand.setBusinessType(entryBillType);
        registerCommand.setBusinessId(entryId);
        registerCommand.setRootBusinessId(entryId);
        registerCommand.setBusinessCode(finishContext.getBillCode());
        registerCommand.setBusinessMutexKey(inboundMutexKey(entryBillType, entryId));
        registerCommand.setSteps(steps);
        SagaInstance saga = sagaService.register(registerCommand);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("入库冲销 Saga 已登记，sagaId={}，entryId={}，guardOperationId={}，reverseOperationId={}，waitForSagaIds={}",
                saga.getId(), entryId, guardPrepareRequest.getOperationId(), reverseRequest.getOperationId(),
                waitForSagaIds);
        return saga.getId();
    }

    /**
     * 构造远程入库步骤公共字段。
     */
    private SagaStepCommand remoteStep(int stepNo, WmsActionTypeEnum action, Integer dependsOnStepNo,
                                       WarehouseOperationReqDto<?> request) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepNo);
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        if (WmsActionTypeEnum.GUARD_PREPARE.equals(action)) {
            step.setFactLevel(SagaFactLevelEnum.REVERSIBLE_RESERVATION.getValue());
            step.setCriticalFlag(0);
        } else if (WmsActionTypeEnum.GUARD_COMMIT.equals(action)) {
            step.setFactLevel(SagaFactLevelEnum.REMOTE_SYNC.getValue());
            step.setCriticalFlag(0);
        } else {
            step.setFactLevel(SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue());
            step.setCriticalFlag(1);
        }
        step.setExecutorKey(WmsSagaRouteEnum.ACTION.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.NO_COMPENSATION.getValue());
        // 确认与冲销写调用结果未知均只查询原操作；动作 4 仅在明确拒绝且没有库存事实时
        // 调用方将此步骤配置为失败后自动取消保护；冲销入库成功后，确认保护结束或更新ERP失败时仍须保留任务等待修复。
        step.setActionType(action.getActionType());
        step.setRequest(request);
        return step;
    }

    /**
     * 为库存操作保护准备步骤登记取消保护（动作20）的补偿步骤。
     * 只有后续入库冲销被明确拒绝且尚未成功修改库存时才执行补偿；冲销结果未知时继续查询原动作4，不取消保护。
     *
     * @param request 已组装的取消库存操作保护请求
     * @param guardPrepareStepNo 被补偿的保护准备正向步骤号
     * @return 取消库存操作保护的补偿步骤
     */
    private SagaStepCommand guardCancelCompensation(WarehouseOperationReqDto<?> request, int guardPrepareStepNo) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(guardPrepareStepNo);
        step.setStepPhase(SagaStepPhaseEnum.COMPENSATION.getValue());
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setCompensationExecutorKey(WmsSagaRouteEnum.ACTION.getValue());
        step.setFactLevel(SagaFactLevelEnum.REVERSIBLE_RESERVATION.getValue());
        step.setCompensatesStepNo(guardPrepareStepNo);
        step.setCriticalFlag(0);
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setActionType(WmsActionTypeEnum.GUARD_CANCEL.getActionType());
        step.setRequest(request);
        return step;
    }

    /**
     * 构造前置出运撤销等待本地步骤：冻结出运撤销 Saga ID 列表作为处理器上下文，等待其全部
     * 完成后才放行动作 18，避免与动作 40 并发派发时读到分配量未释放的瞬时事实而被 51015 拒绝。
     *
     * @param stepNo 步骤号
     * @param waitForSagaIds 同事务登记的出运撤销 Saga ID 集合
     * @return 等待步骤登记命令
     */
    private SagaStepCommand reverseWaitStep(int stepNo, Collection<Long> waitForSagaIds) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepNo);
        step.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        step.setFactLevel(SagaFactLevelEnum.ERP_LOCAL.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(EntryReverseWaitSagaHandler.HANDLER_KEY);
        step.setHandlerPayload(JSON.toJSONString(new ArrayList<>(waitForSagaIds)));
        return step;
    }

    /**
     * 构造等待步骤的空操作补偿。自动补偿判定要求每个已成功的正向步骤都存在对应补偿步骤，
     * 缺失时动作 4 被明确拒绝将无法进入补偿阶段，动作 18 的保护锁量再也释放不了。
     *
     * @param stepNo 被补偿的等待步骤号
     * @return 等待步骤补偿登记命令
     */
    private SagaStepCommand waitReleaseCompensation(int stepNo) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepNo);
        step.setStepPhase(SagaStepPhaseEnum.COMPENSATION.getValue());
        step.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        step.setFactLevel(SagaFactLevelEnum.ERP_LOCAL.getValue());
        step.setCriticalFlag(0);
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setCompensatesStepNo(stepNo);
        step.setHandlerKey(EntryReverseWaitReleaseSagaHandler.HANDLER_KEY);
        return step;
    }

    /**
     * 构造 ERP 本地步骤公共字段。
     */
    private SagaStepCommand localStep(int stepNo, int dependsOnStepNo,
                                      String handlerKey, String handlerPayload) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepNo);
        step.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        step.setDependsOnStepNo(dependsOnStepNo);
        step.setFactLevel(SagaFactLevelEnum.ERP_LOCAL.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(handlerKey);
        step.setHandlerPayload(handlerPayload);
        return step;
    }

    /**
     * 按"入库单 + REVOKE 事件"精确判断活动冲销 Saga，不误判确认链路。
     */
    private boolean isRevokeActive(Integer entryBillType, Long entryId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        long count = sagaService.count(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, entryBillType)
                .eq(SagaInstance::getBusinessId, entryId)
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.REVOKE.getEventType())
                .eq(SagaInstance::getOrgId, user.getOrgId())
                .isNotNull(SagaInstance::getActiveBusinessKey));
        return count > 0;
    }

    /**
     * 取"入库单 + REVOKE 事件"当前活动冲销 Saga 的 ID，无活动冲销时返回 null。
     *
     * <p>幂等跳过时也要把已存在的那个实例回传给调用方：下游在途关闭必须等的是真正会写冲销
     * 流水的那个 Saga，而不是因为本次登记被跳过就以为没有前置。</p>
     *
     * @param entryBillType 入库单业务类型
     * @param entryId       入库单 ID
     * @return 活动冲销 Saga ID；不存在时 null
     */
    private Long activeRevokeSagaId(Integer entryBillType, Long entryId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return sagaService.list(new LambdaQueryWrapper<SagaInstance>()
                        .select(SagaInstance::getId)
                        .eq(SagaInstance::getBusinessType, entryBillType)
                        .eq(SagaInstance::getBusinessId, entryId)
                        .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.REVOKE.getEventType())
                        .eq(SagaInstance::getOrgId, user.getOrgId())
                        .isNotNull(SagaInstance::getActiveBusinessKey))
                .stream().findFirst().map(SagaInstance::getId).orElse(null);
    }

    /**
     * 按"单据 + SUBMIT 事件"精确判断活动确认 Saga，不把冲销等其他事件误判为确认已登记。
     *
     * <p>供登记入口幂等跳过，也供调用方在准备确认操作号时判断是否沿用当前操作号：
     * 活动确认 Saga 存在时登记会幂等跳过，操作号必须保持不变供其完成校验回读。</p>
     *
     * @param entryBillType 入库单业务类型
     * @param entryId       入库单 ID
     * @return 是否存在活动确认 Saga
     */
    public boolean isConfirmActive(Integer entryBillType, Long entryId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        long count = sagaService.count(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, entryBillType)
                .eq(SagaInstance::getBusinessId, entryId)
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.SUBMIT.getEventType())
                .eq(SagaInstance::getOrgId, user.getOrgId())
                .isNotNull(SagaInstance::getActiveBusinessKey));
        return count > 0;
    }

    /**
     * 确认与冲销共享同一库存事实，必须使用同一活动互斥键；键值按组织外单据身份生成，
     * 组织隔离由 Saga 表查询与唯一约束继续保证。
     */
    private String inboundMutexKey(Integer entryBillType, Long entryId) {
        return "INBOUND_FACT|" + entryBillType + "|" + entryId;
    }
}
