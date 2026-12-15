package com.huake.erp.wms.service;

import org.springframework.transaction.annotation.Transactional;
import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.wms.api.dto.AllocationSaveReqDto;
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
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * 销售出运计划库存分配与 Saga 底座之间的业务适配服务。
 *
 * <p>库存分配是独立业务事件，只冻结并登记本次分配请求。后续拣货、出库和取消分配
 * 分别登记自己的 Saga，避免用一个跨单据生命周期的长流程串联所有操作。</p>
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Slf4j
@Service
public class InvoiceAllocationSagaService {

    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;

    @Resource
    private SagaCoordinatorService sagaService;

    @Resource
    private ObjectProvider<SagaExecutor> sagaExecutorProvider;

    /**
     * 在当前审批事务内登记普通拣配库存分配。
     *
     * <p>跨销售订单合并单按订单拆分为 N 个分配请求，并入同一 Saga 的 N 个远程步骤
     * 线性串联（活动业务键按拣配单维度互斥，按订单登记多个 Saga 会互相冲突）；
     * 普通单等价单步骤。</p>
     *
     * @param rootInvoiceId 根出运计划单 ID
     * @param packingId 拣配包装单 ID
     * @param packingCode 拣配包装单编号
     * @param requests 按销售订单拆分的分配请求（至少一条）
     */
    @Transactional(rollbackFor = Exception.class)
    public void registerPackingAllocation(Long rootInvoiceId, Long packingId, String packingCode,
                                          List<WarehouseOperationReqDto<AllocationSaveReqDto>> requests) {
        saleQuantityGate.holdInvoices(List.of(rootInvoiceId));

        List<SagaStepCommand> steps = new ArrayList<>(requests.size());
        for (int index = 0; index < requests.size(); index++) {
            steps.add(allocateStep(requests.get(index), index + 1));
        }
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.ALLOCATE.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        command.setBusinessId(packingId);
        command.setRootBusinessId(rootInvoiceId);
        command.setBusinessCode(packingCode);
        command.setSteps(steps);

        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> sagaExecutorProvider.getObject().executeSaga(saga.getId()));
        log.info("销售普通拣配库存分配 Saga 已登记，sagaId={}，rootInvoiceId={}，packingId={}，stepCount={}，firstOperationId={}",
                saga.getId(), rootInvoiceId, packingId, steps.size(), requests.get(0).getOperationId());
    }

    /**
     * 构造动作 5 分配步骤（多请求时线性依赖前一步，保证按订单串行落库）。
     */
    private SagaStepCommand allocateStep(WarehouseOperationReqDto<AllocationSaveReqDto> request, int stepNo) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepNo);
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        step.setFactLevel(SagaFactLevelEnum.REVERSIBLE_ALLOCATION.getValue());
        step.setExecutorKey(WmsSagaRouteEnum.ALLOCATE.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        // WMS明确拒绝分配时，结束该失败任务并解除后续操作限制，允许人工重新分配。
        step.setFailureHandlerKey(InvoiceAllocationFailureSagaHandler.HANDLER_KEY);
        step.setActionType(WmsActionTypeEnum.ALLOCATE.getActionType());
        step.setDependsOnStepNo(stepNo - 1 == 0 ? null : stepNo - 1);
        step.setRequest(request);
        return step;
    }
}
