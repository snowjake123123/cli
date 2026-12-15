package com.huake.erp.business.service.change;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.entity.sale.BizSaleOrderChange;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.resp.sale.BizSaleOrderBaseChangeVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import java.util.Objects;
import com.huake.erp.business.internal.model.SaleChangeQuantityExecution;
import com.huake.erp.business.internal.model.SaleChangeQuantitySagaContext;
import com.huake.erp.business.internal.model.SaleChangeShipmentPlan;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaExecutor;
import com.huake.erp.saga.SagaRegisterCommand;
import com.huake.erp.saga.SagaStepCommand;
import com.huake.erp.saga.SagaTransactionSupport;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaCompensationPolicyEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 每张销售数量变更单只登记一个处理任务；保存请求和操作号，失败时继续原任务，不重新生成请求。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class SaleChangeQuantitySagaService {

    @Resource
    private SagaCoordinatorService coordinator;
    @Resource
    private SagaExecutor executor;

    /**
     * 查询本变更单的数量处理进度和业务数据是否已更新完成，写入详情返回值；不新建任务或修改历史状态。
     *
     * @param change 已通过详情权限校验的变更
     * @param result 现有详情响应
     */
    public void fillProgress(BizSaleOrderChange change, BizSaleOrderBaseChangeVo result) {
        log.debug("查询销售数量变更任务进度，changeId={}", change.getId());
        result.setQuantityBusinessApplied(Objects.equals(change.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue()));
        result.setQuantitySagaActive(false);
        List<SagaInstance> instances = coordinator.list(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .eq(SagaInstance::getBusinessType, change.getSourceOrderType())
                .eq(SagaInstance::getBusinessId, change.getId()).eq(SagaInstance::getRootBusinessId, change.getSourceOrderId())
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.CHANGE.getEventType()));
        if (instances.size() > 1) {
            throw inconsistent(change.getId(), "数量执行组不唯一");
        }
        if (!instances.isEmpty()) {
            SagaInstance instance = instances.get(0);
            result.setQuantitySagaId(instance.getId());
            result.setQuantitySagaStatus(instance.getSagaStatus());
            result.setQuantitySagaActive(instance.getActiveBusinessKey() != null);
            result.setQuantitySagaErrorCode(instance.getLastErrorCode());
            result.setQuantitySagaErrorMessage(instance.getLastErrorMessage());
        }
    }

    /**
     * 方案只有ERP本地数据更新时，直接随审批事务完成，不创建空处理任务。
     *
     * @param execution 登记时保存的执行方案
     * @return 是否需要取消外部审批或调用WMS；这些操作不能随当前ERP事务一起回滚
     */
    public boolean requiresSaga(SaleChangeQuantityExecution execution) {
        return !execution.writes().shipment().approvals().isEmpty() || !execution.factoryIds().isEmpty() || !execution.actions().picks().isEmpty()
                || !execution.actions().allocations().isEmpty() || execution.actions().commitment() != null;
    }

    /**
     * 审批通过与任务登记在同一事务提交，提交后开始执行；任务失败时不自动解冻销售订单或冲销库存。
     *
     * @param change 已按旧状态校验通过的当前审批版本
     * @param execution 本次完整执行方案
     */
    public void register(BizSaleOrderChange change, SaleChangeQuantityExecution execution) {
        SaleChangeQuantitySagaContext context = new SaleChangeQuantitySagaContext(change.getId(), execution);
        String payload = JSON.toJSONString(context);
        // 在库存任务登记前确认清理范围可完整写入并恢复，避免远程步骤完成后漏处理本地单据。
        SaleChangeShipmentPlan shipment = execution.writes().shipment();
        if (!shipment.invoiceRebuilds().isEmpty() || !shipment.packingCancellations().isEmpty() || !shipment.inspectionSkus().isEmpty()) {
            SaleChangeShipmentPlan restored = JSON.parseObject(payload, SaleChangeQuantitySagaContext.class)
                    .execution().writes().shipment();
            if (!shipment.invoiceRebuilds().equals(restored.invoiceRebuilds())
                    || !shipment.packingCancellations().equals(restored.packingCancellations())
                    || !shipment.inspectionSkus().equals(restored.inspectionSkus())) {
                throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
            }
        }
        LocalDateTime effectiveAt = LocalDateTime.now();
        List<SagaStepCommand> steps = new ArrayList<>();
        // 1. 先取消相关单据的审批；取消失败时保留任务及销售冻结状态。
        if (!execution.factoryIds().isEmpty()) {
            steps.add(local(steps.size() + 1, SaleChangeFactoryPrepareSagaHandler.HANDLER_KEY, payload));
        }
        if (!execution.writes().shipment().approvals().isEmpty()) {
            steps.add(local(steps.size() + 1, SaleChangeFulfillmentPrepareSagaHandler.HANDLER_KEY, payload));
        }
        // 2. 只撤销普通未出库部分；操作号由本次变更和固定步骤序号生成，重试继续使用同一操作号。
        execution.actions().picks().forEach(data -> steps.add(remote(steps.size() + 1,
                WmsActionTypeEnum.PICK_CANCEL, data, change.getId(), effectiveAt)));
        execution.actions().allocations().forEach(data -> steps.add(remote(steps.size() + 1,
                WmsActionTypeEnum.ALLOCATION_CANCEL, data, change.getId(), effectiveAt)));
        if (execution.actions().commitment() != null) {
            steps.add(remote(steps.size() + 1, WmsActionTypeEnum.SALES_INVENTORY_COMMITMENT_ADJUST,
                    execution.actions().commitment(), change.getId(), effectiveAt));
            steps.add(local(steps.size() + 1, SaleChangeQuantityCostSagaHandler.HANDLER_KEY, payload));
        }
        steps.add(local(steps.size() + 1, SaleChangeQuantityCompleteSagaHandler.HANDLER_KEY, payload));
        // 3. 同一销售订单只允许一个数量变更任务执行，不同变更单ID也不能同时处理。
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.CHANGE.getEventType());
        command.setBusinessType(change.getSourceOrderType());
        command.setBusinessId(change.getId());
        command.setRootBusinessId(change.getSourceOrderId());
        command.setBusinessCode(change.getChangeCode());
        command.setBusinessMutexKey("SALE-CHANGE-QUANTITY|" + change.getSourceOrderType() + "|" + change.getSourceOrderId());
        command.setOldStateJson(payload);
        command.setSteps(steps);
        SagaInstance instance = coordinator.register(command);
        SagaTransactionSupport.afterCommit(() -> executor.executeSaga(instance.getId()));
        log.info("销售数量变更处理任务已登记，changeId={}，saleId={}，sagaId={}，stepCount={}",
                change.getId(), change.getSourceOrderId(), instance.getId(), steps.size());
    }

    /**
     * 本地步骤依次执行，业务数据、单据状态和步骤成功标记在同一事务提交。
     */
    private SagaStepCommand local(int number, String handler, String payload) {
        SagaStepCommand step = base(number, SagaStepTypeEnum.LOCAL.getValue(), SagaFactLevelEnum.ERP_LOCAL.getValue());
        step.setHandlerKey(handler);
        step.setHandlerPayload(payload);
        return step;
    }

    /**
     * 登记任务时保存操作号、操作时间和完整请求；WMS响应不确定时先按原操作号查询结果。
     */
    private SagaStepCommand remote(int number, WmsActionTypeEnum action, Object data, Long changeId, LocalDateTime time) {
        WarehouseOperationReqDto<Object> request = new WarehouseOperationReqDto<>();
        request.setOperationId("ERP-SALE-CHANGE-" + changeId + "-" + changeId + "-" + number);
        request.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
        request.setTenantId(SecurityUtil.getSimpleUser().getTenantId());
        request.setEffectiveAt(time);
        request.setData(data);
        SagaStepCommand step = base(number, SagaStepTypeEnum.REMOTE.getValue(),
                SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        step.setExecutorKey(WmsSagaRouteEnum.ACTION.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setActionType(action.getActionType());
        step.setRequest(request);
        return step;
    }

    /**
     * 失败时重试原请求，不自动解冻销售订单。
     *
     * @param number 步骤序号
     * @param type 步骤类型
     * @param factLevel 本步骤结果的类别，与Saga框架约定值一致
     * @return 共用步骤配置
     */
    private SagaStepCommand base(int number, Integer type, String factLevel) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(number);
        step.setStepType(type);
        step.setFactLevel(factLevel);
        step.setDependsOnStepNo(number == 1 ? null : number - 1);
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        return step;
    }

    private ServiceException inconsistent(Object id, String reason) {
        ServiceException exception = new ServiceException(CommonErrorCode.OPERATION_ERROR);
        exception.initCause(new IllegalStateException("销售变更处理异常，id=" + id + "，reason=" + reason));
        return exception;
    }
}
