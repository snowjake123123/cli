package com.huake.erp.business.service.wms;

import org.springframework.transaction.annotation.Transactional;
import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.dao.BizSupplyPlanMapper;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.service.wms.model.SupplyPlanSubmitContext;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanEditVo;
import com.huake.erp.business.vo.req.change.BizSupplyStockDeductionContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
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
import com.huake.erp.wms.api.dto.ReservationCreateReqDto;
import com.huake.erp.wms.api.dto.SalesInventoryCommitmentAdjustReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * 供货计划销售库存承诺 Saga 登记服务。
 *
 * <p>提交事务内登记创建占用（动作 0），作废、关闭、撤回事务内登记承诺清零
 * （动作 38），销售变更事务内登记承诺调整（动作 38）并串行归属成本结转本地步骤。
 * 操作号与生效时间同取登记事务内刷新的单据业务时间，同一事件重复登记报文摘要
 * 一致可幂等复用；提交后由 Saga 底座派发。提交占用成功后串行业务完成，明确拒绝时
 * 恢复未完成并关闭失败任务；作废、关闭、撤回和变更已有本地事实，失败仍保留修复闸门，
 * 直至按冻结报文恢复成功。</p>
 *
 * @author 杨海生
 * @since 2026-08-27
 */
@Slf4j
@Service
public class SupplyPlanReservationSagaService {

    /**
     * 供货计划在 Saga 业务单据类型中的编码。
     */
    private static final int SUPPLY_PLAN_BILL_TYPE = BizSourceBillTypeEnum.SUPPLY_PLAN.getValue();

    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;

    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaExecutor dispatchExecutor;
    @Resource
    private BizSupplyPlanMapper supplyPlanMapper;
    @Resource
    private SupplyPlanReservationRemoteService supplyPlanReservationRemoteService;

    /**
     * 在提交事务内登记供货计划创建占用 Saga（动作 0）。
     *
     * <p>无标准仓库存备货行时本次提交不产生占用；同单存在未终态库存 Saga 时
     * 稳定阻断提交，避免重复占用或在途释放被新占用覆盖。</p>
     *
     * @param plan 供货计划
     * @param products 供货计划产品
     * @param signPlace 提交时解析的采购签约地点
     * @return 是否登记了需要等待 WMS 成功的占用及业务完成任务
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean registerReserve(BizSupplyPlanBase plan, List<BizSupplyPlanProduct> products, String signPlace) {
        saleQuantityGate.holdPlans(List.of(plan.getId()));

        // 1. 同一供货计划已有未结束的库存处理任务时，拒绝登记新的库存操作。
        rejectActiveSaga(plan.getId());
        // 2. 刷新并读取事件业务时间，操作号毫秒后缀与生效时间同源。
        LocalDateTime eventTime = requireEventTime(plan.getId());
        String operationId = "ERP-SP-RESERVE-" + plan.getId() + "-" + millis(eventTime);
        // 3. 组装冻结报文；无库存备货行时无需登记占用。
        WarehouseOperationReqDto<ReservationCreateReqDto> request = supplyPlanReservationRemoteService
                .buildReserveRequest(plan, products, operationId, eventTime);
        if (request == null) {
            log.info("供货计划无标准仓库存备货行，跳过占用登记，planId={}", plan.getId());
            return false;
        }
        // 4. 与采购入库一致：远程成功后才允许执行冻结的本地完成步骤。
        BizSupplyPlanEditVo submission = new BizSupplyPlanEditVo();
        BeanUtils.copyProperties(plan, submission);
        submission.setSupplyPlanProducts(products);
        submission.setSignPlace(signPlace);
        SupplyPlanSubmitContext context = new SupplyPlanSubmitContext();
        context.setPlanId(plan.getId());
        context.setSourceOrderId(plan.getSourceOrderId());
        context.setOrgId(plan.getOrgId());
        context.setPvId(SecurityUtil.getUser().getPvId());
        context.setSubmission(submission);
        SagaStepCommand reserveStep = remoteStep(1, WmsActionTypeEnum.RESERVE, null, request);
        reserveStep.setFailureHandlerKey(SupplyPlanSubmitFailureSagaHandler.HANDLER_KEY);
        SagaStepCommand finishStep = localStep(2, SupplyPlanSubmitCompletionSagaHandler.HANDLER_KEY, 1);
        finishStep.setHandlerPayload(JSON.toJSONString(context));
        register(SagaBusinessEventTypeEnum.SUBMIT.getEventType(), plan.getId(), plan.getId(), plan.getCode(),
                List.of(reserveStep, finishStep), "SUPPLY_PLAN_SUBMIT:" + plan.getOrgId() + ":" + plan.getSourceOrderId());
        return true;
    }

    /**
     * 在作废、关闭或撤回事务内登记承诺清零 Saga（动作 38 + 归属成本结转）。
     *
     * <p>占用 Saga 未终态时稳定阻断，先完成占用再释放；无承诺行时跳过登记。</p>
     *
     * @param plan 供货计划
     * @param products 供货计划产品
     */
    @Transactional(rollbackFor = Exception.class)
    public void registerClose(BizSupplyPlanBase plan, List<BizSupplyPlanProduct> products) {
        registerClose(plan, products, List.of());
    }

    /**
     * 在关闭事务内登记承诺清零 Saga，等待本次全部出运清理成功后再释放未出库占用。
     *
     * <p>复用已有冲销等待步骤；无前置清理时保持动作 38 与归属成本结转两步结构。
     * 已出库量由 WMS 关闭语义保留，不冲销出库，也不重复释放其已消耗占用。</p>
     *
     * @param plan 供货计划
     * @param products 供货计划产品
     * @param waitForSagaIds 本次登记的出运关闭清理 Saga ID 集合；空表示无需等待
     */
    @Transactional(rollbackFor = Exception.class)
    public void registerClose(BizSupplyPlanBase plan, List<BizSupplyPlanProduct> products,
                              Collection<Long> waitForSagaIds) {
        saleQuantityGate.holdPlans(List.of(plan.getId()));

        log.info("登记供货计划终止释放，planId={}，waitForSagaIds={}", plan.getId(), waitForSagaIds);
        // 1. 同一供货计划的占用或其他库存处理尚未结束时，拒绝本次操作。
        rejectActiveSaga(plan.getId());
        // 2. 刷新并读取事件业务时间并组装清零报文。
        LocalDateTime eventTime = requireEventTime(plan.getId());
        String operationId = "ERP-SP-CLOSE-" + plan.getId() + "-" + millis(eventTime);
        WarehouseOperationReqDto<SalesInventoryCommitmentAdjustReqDto> request =
                supplyPlanReservationRemoteService.buildCloseAdjustRequest(
                        plan, products, operationId, eventTime);
        if (request == null) {
            log.info("供货计划无承诺行，跳过释放登记，planId={}", plan.getId());
            return;
        }
        // 3. 有前置清理时先等待全部成功，再调整承诺并结转归属成本（TX-177）。
        registerAdjustSaga(SagaBusinessEventTypeEnum.REVOKE.getEventType(), plan.getId(), plan.getId(),
                plan.getCode(), request, waitForSagaIds);
    }

    /**
     * 在撤回事务内登记承诺退出 Saga（动作 38 + 归属成本结转）。
     *
     * <p>撤回只退出本单那一份承诺，目标量取源单下剩余已提交计划单的桶累计量。占用桶归属销售订单、
     * 键上不含供货计划单身份，按关闭语义清零会把同单兄弟计划单的占用一起抹掉（出运计划单备货数量归 0）。</p>
     *
     * @param plan 被撤回的供货计划
     * @param products 被撤回供货计划的产品
     */
    @Transactional(rollbackFor = Exception.class)
    public void registerRevoke(BizSupplyPlanBase plan, List<BizSupplyPlanProduct> products) {
        saleQuantityGate.holdPlans(List.of(plan.getId()));

        log.info("登记供货计划撤回承诺退出，planId={}，sourceOrderId={}", plan.getId(), plan.getSourceOrderId());
        // 1. 同一供货计划的占用或其他库存处理尚未结束时，拒绝本次操作。
        rejectActiveSaga(plan.getId());
        // 2. 刷新并读取事件业务时间，按剩余生效单冻结退出报文。
        LocalDateTime eventTime = requireEventTime(plan.getId());
        String operationId = "ERP-SP-REVOKE-" + plan.getId() + "-" + millis(eventTime);
        WarehouseOperationReqDto<SalesInventoryCommitmentAdjustReqDto> request =
                supplyPlanReservationRemoteService.buildRevokeAdjustRequest(plan, products, operationId, eventTime);
        if (request == null) {
            log.info("供货计划无承诺行，跳过撤回退出登记，planId={}", plan.getId());
            return;
        }
        // 3. 撤回无前置出运清理，保持动作 38 与归属成本结转两步结构。
        registerAdjustSaga(SagaBusinessEventTypeEnum.REVOKE.getEventType(), plan.getId(), plan.getId(),
                plan.getCode(), request, List.of());
    }

    /**
     * 在销售变更事务内登记承诺调整 Saga（动作 38 + 归属成本结转）。
     *
     * <p>目标数量按变更后产品行与承诺汇总在登记事务内计算并冻结；
     * 无删除、无数量变化且无承诺目标封顶行（已入库超量行）时跳过登记。
     * 同事务登记的出运冲销 Saga（动作 40）未全部终态前承诺调整不得派发——否则 38 先到
     * WMS 会读到被删除/减量行仍"已分配"的瞬时事实被 51008 拒绝（TX-177），故传入冲销
     * Saga ID 时先插入本地等待步骤串行收口。</p>
     *
     * @param plan 供货计划
     * @param products 变更后的供货计划产品
     * @param context 变更扣减上下文（删除/更新 SKU 行与承诺目标封顶映射）
     * @param reverseSagaIds 同事务登记的出运冲销 Saga ID 集合；空表示无需等待
     * @param changeId 销售变更单 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void registerChange(BizSupplyPlanBase plan, List<BizSupplyPlanProduct> products,
                               BizSupplyStockDeductionContext context,
                               Collection<Long> reverseSagaIds, Long changeId) {
        if (CollUtil.isEmpty(context.getRemoveProductSkuList()) && CollUtil.isEmpty(context.getUpdateProductSkuList())
                && (context.getSkuCommitmentTargetMap() == null
                        || context.getSkuCommitmentTargetMap().isEmpty())) {
            return;
        }
        saleQuantityGate.holdPlans(List.of(plan.getId()));
        // 1. 同一供货计划的占用、释放或上一次数量调整尚未结束时，拒绝本次操作。
        rejectActiveSaga(plan.getId());
        // 2. 刷新并读取事件业务时间并按变更后数量冻结调整报文。
        LocalDateTime eventTime = requireEventTime(plan.getId());
        String operationId = "ERP-SP-CHANGE-" + changeId + "-" + millis(eventTime);
        WarehouseOperationReqDto<SalesInventoryCommitmentAdjustReqDto> request =
                supplyPlanReservationRemoteService.buildChangeAdjustRequest(
                        plan, products, context.getRemoveProductSkuList(), context.getUpdateProductSkuList(),
                        context.getSkuCommitmentTargetMap(), operationId, eventTime);
        if (request == null) {
            log.info("销售变更无承诺调整行，跳过调整登记，planId={}，changeId={}", plan.getId(), changeId);
            return;
        }
        // 3. 登记本次销售变更的库存占用调整任务，同时记录所属供货计划，防止同计划发起新的库存操作；
        // 先等待此前登记的冲销任务全部结束，再执行占用调整（动作38），避免两类操作同时修改库存。
        registerAdjustSaga(SagaBusinessEventTypeEnum.CHANGE.getEventType(), changeId, plan.getId(),
                plan.getCode(), request, reverseSagaIds);
    }

    /**
     * 登记承诺调整 Saga：有前置冲销 Saga 时先插入本地等待步骤，等其全部完成后才派发
     * 远程动作 38，再串行归属成本结转本地步骤；无冲销时保持原有两步结构。
     */
    private void registerAdjustSaga(String eventType, Long businessId, Long rootBusinessId,
                                     String businessCode,
                                     WarehouseOperationReqDto<SalesInventoryCommitmentAdjustReqDto> request,
                                     Collection<Long> waitForSagaIds) {
        boolean waitReverse = CollUtil.isNotEmpty(waitForSagaIds);
        int adjustStepNo = waitReverse ? 2 : 1;
        List<SagaStepCommand> steps = new ArrayList<>();
        if (waitReverse) {
            steps.add(reverseWaitStep(1, waitForSagaIds));
        }
        steps.add(remoteStep(adjustStepNo, WmsActionTypeEnum.SALES_INVENTORY_COMMITMENT_ADJUST,
                waitReverse ? 1 : null, request));
        steps.add(localStep(adjustStepNo + 1, SupplyPlanOwnershipSettleSagaHandler.HANDLER_KEY, adjustStepNo));
        register(eventType, businessId, rootBusinessId, businessCode, steps);
    }

    /**
     * 构造前置冲销等待本地步骤：冻结冲销 Saga ID 列表作为处理器上下文，等待其全部终态
     * 完成后才放行承诺调整，避免动作 38 与动作 40 并发派发读到"已分配"瞬时事实（TX-177）。
     *
     * @param stepNo 步骤号
     * @param waitForSagaIds 同事务登记的冲销 Saga ID 集合
     * @return 等待步骤登记命令
     */
    private SagaStepCommand reverseWaitStep(int stepNo, Collection<Long> waitForSagaIds) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepNo);
        step.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        step.setFactLevel(SagaFactLevelEnum.ERP_LOCAL.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(SupplyPlanReverseWaitSagaHandler.HANDLER_KEY);
        step.setHandlerPayload(JSON.toJSONString(new ArrayList<>(waitForSagaIds)));
        return step;
    }

    /**
     * 登记并注册提交后派发；登记与业务事务同生共死，回滚时不产生无主 WMS 调用。
     */
    private void register(String eventType, Long businessId, Long rootBusinessId,
                          String businessCode, List<SagaStepCommand> steps) {
        register(eventType, businessId, rootBusinessId, businessCode, steps, null);
    }

    private void register(String eventType, Long businessId, Long rootBusinessId,
                          String businessCode, List<SagaStepCommand> steps, String mutexKey) {
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(eventType);
        command.setBusinessType(SUPPLY_PLAN_BILL_TYPE);
        command.setBusinessId(businessId);
        command.setRootBusinessId(rootBusinessId);
        command.setBusinessCode(businessCode);
        command.setBusinessMutexKey(mutexKey);
        command.setSteps(steps);
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("供货计划库存承诺 Saga 已登记，sagaId={}，eventType={}，businessId={}，rootBusinessId={}",
                saga.getId(), eventType, businessId, rootBusinessId);
    }

    /**
     * 构造远程步骤公共字段：占用与承诺调整均按不可逆库存事实等级重试，不自动补偿、
     * 默认不配置失败收尾；提交占用由调用方配置明确拒绝收尾，其余链路保留修复闸门。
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
        step.setActionType(action.getActionType());
        step.setRequest(request);
        return step;
    }

    /**
     * 构造本地步骤：归属成本结转，只重试 ERP 本地结转，不再调用 WMS。
     */
    private SagaStepCommand localStep(int stepNo, String handlerKey, Integer dependsOnStepNo) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepNo);
        step.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        step.setDependsOnStepNo(dependsOnStepNo);
        step.setFactLevel(SagaFactLevelEnum.ERP_LOCAL.getValue());
        // 登记校验要求失败策略必填：本地结转只重试 ERP 侧处理，不再调用 WMS
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(handlerKey);
        return step;
    }

    /**
     * 同一供货计划存在未结束的库存处理任务时，拒绝新的库存操作。
     *
     * @param planId 供货计划 ID
     */
    private void rejectActiveSaga(Long planId) {
        if (sagaService.existsActiveSaga(SUPPLY_PLAN_BILL_TYPE, planId)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
    }

    /**
     * 刷新并返回事件冻结时间：与单据状态推进同事务写入业务时间，同一事件重复
     * 登记生成相同操作号与报文摘要，驳回或撤回后重新提交业务时间已刷新，自然
     * 生成新事件操作号。
     *
     * <p>业务时间缺失属于数据完整性异常，直接拒绝登记并回滚业务事务；
     * 用当前时间兜底会破坏报文摘要的幂等复用，不允许。</p>
     *
     * @param planId 供货计划 ID
     * @return 事件冻结时间
     */
    private LocalDateTime requireEventTime(Long planId) {
        supplyPlanMapper.update(null, new LambdaUpdateWrapper<BizSupplyPlanBase>()
                .eq(BizSupplyPlanBase::getId, planId)
                .eq(BizSupplyPlanBase::getOrgId, SecurityUtil.getUser().getOrgId())
                .set(BizSupplyPlanBase::getUpdateTime, new Date()));
        BizSupplyPlanBase current = supplyPlanMapper.selectById(planId);
        if (current == null) {
            log.error("供货计划不存在或已被删除，拒绝登记库存承诺 Saga，planId={}", planId);
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, planId);
        }
        if (current.getUpdateTime() == null) {
            log.error("供货计划业务时间为空，拒绝登记库存承诺 Saga，planId={}", planId);
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, planId);
        }
        return LocalDateTime.ofInstant(current.getUpdateTime().toInstant(), ZoneId.systemDefault());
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
}
