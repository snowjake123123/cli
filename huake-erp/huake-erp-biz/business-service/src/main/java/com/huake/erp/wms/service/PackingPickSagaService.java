package com.huake.erp.wms.service;

import org.springframework.transaction.annotation.Transactional;
import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.wms.api.dto.PickCancelReqDto;
import com.huake.erp.wms.api.dto.PickConfirmReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.dao.WmsPackingAllocationPostProcessMapper;
import com.huake.erp.wms.dao.WmsPackingBaseMapper;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaCompensationPolicyEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.wms.internal.model.PackingPickSagaContext;
import com.huake.erp.saga.SagaExecutor;
import com.huake.erp.saga.SagaRegisterCommand;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaStepCommand;
import com.huake.erp.saga.SagaTransactionSupport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 拣配包装单确认拣货与 Saga 底座之间的业务适配服务。
 *
 * <p>一个拣配单只登记一个包含全部产品和 SKU 的动作 7 远程步骤，随后用一个 ERP
 * 本地步骤完成出库单、报关单证和状态回写。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class PackingPickSagaService {

    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;

    @Resource
    private SagaCoordinatorService sagaService;

    @Resource
    private ObjectProvider<SagaExecutor> sagaExecutorProvider;

    @Resource
    private WmsPackingAllocationPostProcessMapper allocationPostProcessMapper;

    @Resource
    private WmsPackingBaseMapper packingBaseMapper;

    /**
     * 判断拣配包装单是否已有活动确认拣货 Saga。
     *
     * @param packingId 拣配包装单 ID
     * @return 是否已受理且尚未完成
     */
    public boolean isPickActive(Long packingId) {
        WmsPackingBase packing = packingBaseMapper.selectById(packingId);
        return packing != null && sagaService.existsActiveSaga(
                BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), packing.getSourceOrderId());
    }

    /**
     * 判断拣配单是否仍有分配、换配后处理或确认拣货正在执行。
     *
     * @param packingId 拣配包装单 ID
     * @return 是否正在处理库存业务
     */
    public boolean isProcessing(Long packingId) {
        return isProcessing(List.of(packingId));
    }

    /**
     * 批量判断拣配单是否仍有分配、换配后处理或确认拣货正在执行。
     *
     * @param packingIds 拣配包装单 ID 列表
     * @return 是否至少有一个单据正在处理库存业务
     */
    public boolean isProcessing(List<Long> packingIds) {
        return isProcessing(packingIds, (Long) null);
    }

    /**
     * 批量检查拣配单是否仍有未结束的分配、换配后处理或确认拣货任务，可排除当前任务。
     * 出运计划撤回任务清理自己的下游拣配单时，传入该任务ID以免阻止自身处理；普通入口不排除任务，其他未结束任务仍会阻止操作。
     *
     * @param packingIds 拣配包装单 ID 列表
     * @param excludeSagaId 需要排除的 Saga 实例 ID；为空时不排除
     * @return 是否至少有一个单据正在处理库存业务
     */
    public boolean isProcessing(List<Long> packingIds, Long excludeSagaId) {
        if (packingIds == null || packingIds.isEmpty()) {
            return false;
        }
        List<Long> rootInvoiceIds = packingBaseMapper.selectBatchIds(packingIds).stream()
                .map(WmsPackingBase::getSourceOrderId).filter(Objects::nonNull).distinct().toList();
        Integer businessType = BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue();
        return sagaService.existsActiveSaga(businessType, rootInvoiceIds, excludeSagaId)
                || allocationPostProcessMapper.countIncompleteByPackingIds(packingIds) > 0;
    }

    /**
     * 批量检查拣配单是否仍有未结束的分配、换配后处理或确认拣货任务，可排除本事务登记的任务。
     * 出运计划作废或关闭时，先登记冲销任务再清理下游拣配单，因此检查时排除本事务刚登记的任务；普通入口不排除任务，其他未结束任务仍会阻止操作。
     *
     * @param packingIds 拣配包装单 ID 列表
     * @param excludeSagaIds 需要排除的 Saga 实例 ID 集合；空集合不排除任何实例
     * @return 是否至少有一个单据正在处理库存业务
     */
    public boolean isProcessing(List<Long> packingIds, List<Long> excludeSagaIds) {
        if (packingIds == null || packingIds.isEmpty()) {
            return false;
        }
        List<Long> rootInvoiceIds = packingBaseMapper.selectBatchIds(packingIds).stream()
                .map(WmsPackingBase::getSourceOrderId).filter(Objects::nonNull).distinct().toList();
        Integer businessType = BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue();
        return sagaService.existsActiveSaga(businessType, rootInvoiceIds, excludeSagaIds)
                || allocationPostProcessMapper.countIncompleteByPackingIds(packingIds) > 0;
    }

    /**
     * 在拣配提交事务内登记整单确认拣货 Saga。
     *
     * <p>跨销售订单合并单按订单拆分为 N 个确认拣货请求，线性串联为同一 Saga 的
     * N 个远程步骤后接单一完成步骤：串行落库与提交期推荐口径一致，完成回写仅一次。</p>
     *
     * @param requests 已冻结的按销售订单拆分的动作 7 请求（至少一条）
     * @param context 已冻结的 ERP 完成上下文
     */
    @Transactional(rollbackFor = Exception.class)
    public void register(List<WarehouseOperationReqDto<PickConfirmReqDto>> requests,
                         PackingPickSagaContext context) {
        saleQuantityGate.holdPackings(List.of(context.getPackingId()));

        String contextJson = JSON.toJSONString(context);
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.PICK.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        command.setBusinessId(context.getPackingId());
        command.setRootBusinessId(context.getSourceOrderId());
        command.setBusinessCode(context.getPackingCode());
        command.setOldStateJson(contextJson);
        List<SagaStepCommand> steps = new ArrayList<>();
        for (int index = 0; index < requests.size(); index++) {
            steps.add(pickStep(requests.get(index), index + 1));
        }
        steps.add(finishStep(contextJson, steps.size() + 1));
        command.setSteps(steps);
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> sagaExecutorProvider.getObject().executeSaga(saga.getId()));
        log.info("拣配包装单整单确认拣货 Saga 已登记，sagaId={}，packingId={}，stepCount={}，firstOperationId={}",
                saga.getId(), context.getPackingId(), steps.size(), requests.get(0).getOperationId());
    }

    /**
     * 在拣配单撤回事务中登记整单撤销拣货任务（动作8）。
     * 按WMS原拣货记录保存撤销请求，事务提交后使用原操作号执行。撤拣成功后不自动恢复拣货；失败时按原操作号重试或交由人工修复。
     * 按出运计划ID和REVOKE事件登记任务，撤回完成前禁止再次提交或换配。合并多个销售订单的拣配单按销售拆分请求，并依次执行各张销售的撤拣。
     *
     * @param requests 按销售订单拆分的撤销拣货请求（普通单 1 条，合并单 N 条）
     * @param packing  拣配包装单
     */
    @Transactional(rollbackFor = Exception.class)
    public void registerCancel(List<WarehouseOperationReqDto<PickCancelReqDto>> requests, WmsPackingBase packing) {
        saleQuantityGate.holdPackings(List.of(packing.getPackingId()));

        log.info("开始登记拣配包装单撤销拣货 Saga，packingId={}，requestCount={}，firstOperationId={}",
                packing.getPackingId(), requests.size(), requests.get(0).getOperationId());
        // 1. 构造动作 8 远程关键步骤：撤销拣货是不可逆库存事实，禁止自动补偿；多请求线性依赖前一步。
        List<SagaStepCommand> steps = new ArrayList<>();
        for (int index = 0; index < requests.size(); index++) {
            steps.add(pickCancelStep(requests.get(index), index + 1));
        }
        // 2. 按出运计划根单 + REVOKE 事件登记 Saga，提交后按原 operationId 派发。
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.REVOKE.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        command.setBusinessId(packing.getPackingId());
        command.setRootBusinessId(packing.getSourceOrderId());
        command.setBusinessCode(packing.getBillCode());
        command.setSteps(steps);
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> sagaExecutorProvider.getObject().executeSaga(saga.getId()));
        log.info("拣配包装单撤销拣货 Saga 已登记，sagaId={}，packingId={}，stepCount={}，firstOperationId={}",
                saga.getId(), packing.getPackingId(), steps.size(), requests.get(0).getOperationId());
    }

    /**
     * 构造整单动作 8 撤销拣货步骤（多请求时线性依赖前一步，保证按订单串行落库）。
     */
    private SagaStepCommand pickCancelStep(WarehouseOperationReqDto<PickCancelReqDto> request, int stepNo) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepNo);
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        // 撤销拣货是不可逆库存事实，成功后禁止自动补偿，失败只按原操作号重试或转修复
        step.setFactLevel(SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue());
        step.setCriticalFlag(1);
        step.setExecutorKey(WmsSagaRouteEnum.ACTION.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.NO_COMPENSATION.getValue());
        step.setActionType(WmsActionTypeEnum.PICK_CANCEL.getActionType());
        step.setDependsOnStepNo(stepNo - 1 == 0 ? null : stepNo - 1);
        step.setRequest(request);
        return step;
    }

    /**
     * 构造整单动作 7 步骤（多请求时线性依赖前一步，保证按订单串行落库）。
     */
    private SagaStepCommand pickStep(WarehouseOperationReqDto<PickConfirmReqDto> request, int stepNo) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepNo);
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        step.setFactLevel(SagaFactLevelEnum.PICKED.getValue());
        step.setExecutorKey(WmsSagaRouteEnum.PICK.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.MANUAL.getValue());
        step.setActionType(WmsActionTypeEnum.PICK.getActionType());
        step.setDependsOnStepNo(stepNo - 1 == 0 ? null : stepNo - 1);
        step.setRequest(request);
        return step;
    }

    /**
     * 构造 ERP 本地完成步骤（位于全部拣货步骤之后）。
     */
    private SagaStepCommand finishStep(String contextJson, int stepNo) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepNo);
        step.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        step.setDependsOnStepNo(stepNo - 1);
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(PackingPickFinishSagaHandler.HANDLER_KEY);
        step.setHandlerPayload(contextJson);
        return step;
    }
}
