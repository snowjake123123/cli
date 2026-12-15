package com.huake.erp.wms.service;

import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import org.springframework.transaction.annotation.Transactional;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.util.SimpleUserContextHolder;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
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
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.SalesRevokeSupersedeReqDto;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import com.huake.erp.wms.internal.model.InvoiceRevokeSagaPlan;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 普通销售出运计划撤回与 Saga 底座之间的技术适配服务。
 *
 * <p>同一撤回事件只登记一个动作 40 远程关键步骤。动作成功后只恢复 ERP 成本逆向
 * 和最终单据撤回，不再补偿 WMS 库存事实。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class InvoiceRevokeSagaService {

    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;

    @Resource
    private SagaCoordinatorService sagaService;

    @Resource
    private ObjectProvider<SagaExecutor> sagaExecutorProvider;

    /**
     * 判断同一出运计划是否仍有未结束的库存处理任务。
     * 同一出运计划的分配、拣货、普通出库或直发尚未结束时，不允许登记新的整单撤回任务。
     *
     * @param rootInvoiceId 根出运计划单 ID
     * @return 是否仍在处理
     */
    public boolean isActive(Long rootInvoiceId) {
        return sagaService.existsActiveSaga(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), rootInvoiceId);
    }

    /**
     * 判断根出运计划是否已有活动撤回 Saga。
     *
     * <p>撤回 Saga 的 businessId 与根单一致，且只识别 REVOKE 事件，供重复撤回做幂等
     * 判断。其它链路活动时不能用本方法的结果吞掉撤回请求，应改为显式阻断。</p>
     *
     * @param rootInvoiceId 根出运计划单 ID
     * @return 是否已有活动撤回 Saga
     */
    public boolean isRevokeActive(Long rootInvoiceId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        long count = sagaService.count(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())
                .eq(SagaInstance::getBusinessId, rootInvoiceId)
                .eq(SagaInstance::getRootBusinessId, rootInvoiceId)
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.REVOKE.getEventType())
                .eq(SagaInstance::getOrgId, user.getOrgId())
                .isNotNull(SagaInstance::getActiveBusinessKey));
        return count > 0;
    }

    /**
     * 在撤回业务事务内登记整单库存撤回 Saga。
     *
     * @param plan 已冻结的动作 40 请求和 ERP 上下文
     */
    @Transactional(rollbackFor = Exception.class)
    public void register(InvoiceRevokeSagaPlan plan) {
        saleQuantityGate.holdInvoices(List.of(plan.context().getRootInvoiceId()));
        String contextJson = JSON.toJSONString(plan.context());
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.REVOKE.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        command.setBusinessId(plan.context().getRootInvoiceId());
        command.setRootBusinessId(plan.context().getRootInvoiceId());
        command.setBusinessCode(plan.context().getRootInvoiceCode());
        command.setOldStateJson(contextJson);
        command.setSteps(List.of(remoteStep(plan), costStep(contextJson), finishStep(contextJson)));
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> sagaExecutorProvider.getObject().executeSaga(saga.getId()));
        log.info("普通销售出运计划整单撤回 Saga 已登记，sagaId={}，invoiceId={}，operationId={}",
                saga.getId(), plan.context().getRootInvoiceId(), plan.request().getOperationId());
    }

    /**
     * 在作废事务中登记整单库存冲销任务。
     * 与撤回共用动作40和成本处理步骤，但最后只通知等待中的入库冲销任务尽快重试，不把已作废单据的状态退回。
     * 出库冲销将货退回库存后，入库冲销才有条件继续；若不主动通知，则等待原定的重试时间。事件类型及业务单据ID与撤回一致，登记前须调用isRevokeActive检查是否已有未结束任务。
     *
     * @param plan 登记任务时保存的动作40请求及ERP单据信息
     * @return 本事务登记的任务ID，供后续检查未结束任务时排除自身
     */
    @Transactional(rollbackFor = Exception.class)
    public Long registerCancel(InvoiceRevokeSagaPlan plan) {
        saleQuantityGate.holdInvoices(List.of(plan.context().getRootInvoiceId()));
        String contextJson = JSON.toJSONString(plan.context());
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.REVOKE.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        command.setBusinessId(plan.context().getRootInvoiceId());
        command.setRootBusinessId(plan.context().getRootInvoiceId());
        command.setBusinessCode(plan.context().getRootInvoiceCode());
        command.setOldStateJson(contextJson);
        command.setSteps(List.of(remoteStep(plan), costStep(contextJson), cancelFinishStep(contextJson)));
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> sagaExecutorProvider.getObject().executeSaga(saga.getId()));
        log.info("出运计划作废库存冲销 Saga 已登记，sagaId={}，invoiceId={}，operationId={}",
                saga.getId(), plan.context().getRootInvoiceId(), plan.request().getOperationId());
        return saga.getId();
    }

    /**
     * 在关闭事务中登记撤拣及取消分配任务。
     * 保留已出库数量，只撤销已拣未出库数量并取消未拣分配；不登记出库冲销，也没有对应的出库成本冲销，只处理销售专用库存转公共库存的成本。
     * 关闭不登记入库冲销，无需通知入库任务重试，因此只有动作40和成本处理两个步骤。事件类型及业务单据ID与撤回、作废一致，登记前须检查是否已有未结束任务。
     *
     * @param plan 登记任务时保存的动作40请求及ERP单据信息
     * @return 本事务登记的任务ID，供后续检查未结束任务时排除自身
     */
    @Transactional(rollbackFor = Exception.class)
    public Long registerClose(InvoiceRevokeSagaPlan plan) {
        saleQuantityGate.holdInvoices(List.of(plan.context().getRootInvoiceId()));
        String contextJson = JSON.toJSONString(plan.context());
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.REVOKE.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        command.setBusinessId(plan.context().getRootInvoiceId());
        command.setRootBusinessId(plan.context().getRootInvoiceId());
        command.setBusinessCode(plan.context().getRootInvoiceCode());
        command.setOldStateJson(contextJson);
        command.setSteps(List.of(remoteStep(plan), costStep(contextJson)));
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> sagaExecutorProvider.getObject().executeSaga(saga.getId()));
        log.info("出运计划关闭阶段量清理 Saga 已登记，sagaId={}，invoiceId={}，operationId={}",
                saga.getId(), plan.context().getRootInvoiceId(), plan.request().getOperationId());
        return saga.getId();
    }

    /**
     * 登记新的作废任务，先持久化停用旧操作，防止旧请求再次执行。旧任务终止与本次登记必须在同一ERP事务中完成。
     *
     * @param plan 本次保存的冲销请求
     * @param supersede 已保存的新旧操作号对应关系
     * @return 新实例ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long registerCancelRebuild(InvoiceRevokeSagaPlan plan, SalesRevokeSupersedeReqDto supersede) {
        saleQuantityGate.holdInvoices(List.of(plan.context().getRootInvoiceId()));
        log.info("开始登记作废替代Saga，invoiceId={}，oldOperationId={}",
                plan.context().getRootInvoiceId(), supersede.getOriginalOperationId());
        // 1. 先登记停用旧操作的步骤；库存冲销、成本处理和ERP更新依次等待前一步成功。
        String contextJson = JSON.toJSONString(plan.context());
        SagaStepCommand seal = baseStep(1, SagaStepTypeEnum.LOCAL.getValue(), null,
                SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        seal.setHandlerKey(InvoiceRevokeSupersedeSagaHandler.HANDLER_KEY);
        seal.setHandlerPayload(JSON.toJSONString(supersede));
        SagaStepCommand remote = remoteStep(plan);
        remote.setStepNo(2);
        remote.setDependsOnStepNo(1);
        SagaStepCommand cost = costStep(contextJson);
        cost.setStepNo(3);
        cost.setDependsOnStepNo(2);
        SagaStepCommand finish = cancelFinishStep(contextJson);
        finish.setStepNo(4);
        finish.setDependsOnStepNo(3);
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.REVOKE.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        command.setBusinessId(plan.context().getRootInvoiceId());
        command.setRootBusinessId(plan.context().getRootInvoiceId());
        command.setBusinessCode(plan.context().getRootInvoiceCode());
        command.setOldStateJson(contextJson);
        command.setSteps(List.of(seal, remote, cost, finish));
        // 2. 提交后才派发执行器，回滚时新旧状态与替代关系一同回滚。
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> executeRebuiltSaga(saga));
        log.info("作废新Saga已登记，sagaId={}，oldOperationId={}，newOperationId={}",
                saga.getId(), supersede.getOriginalOperationId(), supersede.getReplacementOperationId());
        return saga.getId();
    }

    /**
     * 重建方法返回时已恢复调用人上下文，异步派发必须重新绑定新Saga的业务归属。
     */
    private void executeRebuiltSaga(SagaInstance saga) {
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        SimpleUserInfo previousSimple = SimpleUserContextHolder.getContext();
        boolean previousIgnore = TenantIgnoreContext.isIgnored();
        try {
            // 无用户Token的最小身份使Feign使用内部服务凭证，避免借用调用人的Token覆盖目标归属。
            HuakeSecurityContextHolder.setContext(SecurityUserInfo.build(saga.getTenantId(), saga.getOrgId(), saga.getCreateBy()));
            SimpleUserContextHolder.clearContext();
            TenantIgnoreContext.setIgnore(true);
            sagaExecutorProvider.getObject().executeSaga(saga.getId());
        } finally {
            if (!previousIgnore) {
                TenantIgnoreContext.clear();
            }
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
            if (previousSimple == null) {
                SimpleUserContextHolder.clearContext();
            } else {
                SimpleUserContextHolder.setContext(previousSimple);
            }
        }
    }

    private SagaStepCommand remoteStep(InvoiceRevokeSagaPlan plan) {
        SagaStepCommand step = baseStep(1, SagaStepTypeEnum.REMOTE.getValue(), null,
                SagaCompensationPolicyEnum.NO_COMPENSATION.getValue());
        step.setCriticalFlag(1);
        step.setActionType(WmsActionTypeEnum.SALES_INVENTORY_REVOKE.getActionType());
        step.setRequest(plan.request());
        return step;
    }

    private SagaStepCommand costStep(String contextJson) {
        SagaStepCommand step = baseStep(2, SagaStepTypeEnum.LOCAL.getValue(), 1,
                SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(InvoiceRevokeCostSagaHandler.HANDLER_KEY);
        step.setHandlerPayload(contextJson);
        return step;
    }

    private SagaStepCommand finishStep(String contextJson) {
        SagaStepCommand step = baseStep(3, SagaStepTypeEnum.LOCAL.getValue(), 2,
                SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(InvoiceRevokeFinishSagaHandler.HANDLER_KEY);
        step.setHandlerPayload(contextJson);
        return step;
    }

    private SagaStepCommand cancelFinishStep(String contextJson) {
        SagaStepCommand step = baseStep(3, SagaStepTypeEnum.LOCAL.getValue(), 2,
                SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(InvoiceCancelReverseFinishSagaHandler.HANDLER_KEY);
        step.setHandlerPayload(contextJson);
        return step;
    }

    private SagaStepCommand baseStep(int stepNo, int stepType, Integer dependsOnStepNo, int failurePolicy) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepNo);
        step.setStepType(stepType);
        step.setTargetService(SagaStepTypeEnum.REMOTE.getValue().equals(stepType)
                ? WmsSagaRouteEnum.TARGET_SERVICE.getValue() : null);
        step.setFactLevel(SagaStepTypeEnum.REMOTE.getValue().equals(stepType)
                ? SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue() : SagaFactLevelEnum.ERP_LOCAL.getValue());
        if (SagaStepTypeEnum.REMOTE.getValue().equals(stepType)) {
            step.setExecutorKey(WmsSagaRouteEnum.ACTION.getValue());
            step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        }
        step.setDependsOnStepNo(dependsOnStepNo);
        step.setFailurePolicy(failurePolicy);
        return step;
    }
}
