package com.huake.erp.business.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.dao.BizEcommerceOrderBaseMapper;
import com.huake.erp.business.dao.BizEcommerceOutboundBaseMapper;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.entity.BizEcommerceOutboundBase;
import com.huake.erp.business.enums.BizEcommerceOrderLogActionEnum;
import com.huake.erp.business.enums.BizOrderOutboundStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaExecutor;
import com.huake.erp.saga.SagaFailureHandler;
import com.huake.erp.saga.SagaRegisterCommand;
import com.huake.erp.saga.SagaStepCommand;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaTransactionSupport;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaCompensationPolicyEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.wms.api.dto.ReserveAndAllocateReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import com.huake.erp.wms.service.WmsOrderTraceService;
import lombok.extern.slf4j.Slf4j;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SimpleUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 电商订单提交的 WMS 占用 Saga。
 *
 * <p>动作 24 请求与 ERP 完成上下文在提交事务内一次冻结，事务提交后远程派发；
 * 结果未知只按原 operationId 查询。WMS 明确拒绝时清理本次生成的完整出库单快照，
 * 动作成功后才推进订单状态、关联出库单并记录提交日志。</p>
 *
 * @author 杨海生
 * @since 2026-08-26
 */
@Slf4j
@Service
public class EcommerceOrderReservationSagaService implements SagaStepHandler, SagaFailureHandler {

    public static final String HANDLER_KEY = "ECOMMERCE_ORDER_RESERVATION_FINISH";
    private static final String REJECTED_LOG = "电商订单占用被 WMS 明确拒绝，已回退提交审计并清理未关联出库单快照，"
            + "sagaId={}，orderId={}，outboundBillId={}，errorCode={}，errorMessage={}";

    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaExecutor sagaExecutor;
    @Resource
    private BizEcommerceOrderBaseMapper bizEcommerceOrderBaseMapper;
    @Resource
    private BizEcommerceOutboundBaseMapper outboundMapper;
    @Resource
    private BizEcommerceOutboundProductService outboundProductService;
    @Resource
    private BizEcommerceOutboundProductSkuService outboundProductSkuService;
    @Resource
    private BizEcommerceOutboundTransportService outboundTransportService;
    @Resource
    private BizEcommerceOrderAmountService orderAmountService;
    @Resource
    private BizEcommerceOrderListLogService orderListLogService;
    @Resource
    private BizEcommerceOrderLogService orderLogService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private WmsOrderTraceService orderTraceService;

    public boolean isActive(Integer orderType, Long orderId) {
        return sagaService.existsActiveSaga(orderType, orderId);
    }

    /**
     * 登记电商订单动作 24，活动业务键由 Saga 协调器统一裁决并发与幂等。
     *
     * @param order 电商订单
     * @param outbound 本次生成的出库单
     * @param nextFlowStatus 成功后回写的审批状态
     * @param submitDate 本次提交业务时间
     * @param request 冻结的 WMS 请求
     */
    public void register(BizEcommerceOrderBase order, BizEcommerceOutboundBase outbound,
                         Integer nextFlowStatus, Date submitDate,
                         WarehouseOperationReqDto<ReserveAndAllocateReqDto> request) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        EcommerceOrderReservationContext context = new EcommerceOrderReservationContext(
                order.getOrderId(), order.getOrderCode(), order.getOrderType(), order.getCustomerId(),
                outbound.getBillId(), outbound.getBillCode(), nextFlowStatus, submitDate, user.getUserId());
        String payload = JSON.toJSONString(context);

        SagaStepCommand remoteStep = new SagaStepCommand();
        remoteStep.setStepNo(1);
        remoteStep.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        remoteStep.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        remoteStep.setExecutorKey(WmsSagaRouteEnum.ACTION.getValue());
        remoteStep.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        remoteStep.setFactLevel(SagaFactLevelEnum.REVERSIBLE_RESERVATION.getValue());
        remoteStep.setFailurePolicy(SagaCompensationPolicyEnum.NO_COMPENSATION.getValue());
        remoteStep.setFailureHandlerKey(HANDLER_KEY);
        remoteStep.setActionType(WmsActionTypeEnum.RESERVE_AND_ALLOCATE.getActionType());
        remoteStep.setRequest(request);

        SagaStepCommand finishStep = new SagaStepCommand();
        finishStep.setStepNo(2);
        finishStep.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        finishStep.setDependsOnStepNo(1);
        finishStep.setFactLevel(SagaFactLevelEnum.ERP_LOCAL.getValue());
        finishStep.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        finishStep.setHandlerKey(HANDLER_KEY);
        finishStep.setHandlerPayload(payload);

        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.ALLOCATE.getEventType());
        command.setBusinessType(order.getOrderType());
        command.setBusinessId(order.getOrderId());
        command.setRootBusinessId(order.getOrderId());
        command.setBusinessCode(order.getOrderCode());
        command.setOldStateJson(payload);
        command.setSteps(List.of(remoteStep, finishStep));
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> sagaExecutor.executeSaga(saga.getId()));
        log.info("电商订单占用 Saga 已登记，sagaId={}，orderId={}，outboundBillId={}，operationId={}",
                saga.getId(), order.getOrderId(), outbound.getBillId(), request.getOperationId());
    }

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        complete(context(step.getHandlerPayload()));
    }

    /**
     * 在独立本地事务中完成动作 24 后续状态推进；重复执行时按已关联出库单幂等返回。
     *
     * @param context 登记时冻结的订单和出库单上下文
     */
    @Transactional(rollbackFor = Exception.class)
    public void complete(EcommerceOrderReservationContext context) {
        BizEcommerceOrderBase current = bizEcommerceOrderBaseMapper.selectById(context.getOrderId());
        if (current == null) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        if (Objects.equals(current.getOutboundBillId(), context.getOutboundBillId())
                && Objects.equals(current.getOrderStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
            // 订单状态已被出库单提交链路（refreshByOutbound）先行写入时，仍需收敛提交冻结的审计字段
            healFrozenAuditFields(current, context);
            if (JHLongUtil.isNotNullOrZero(context.getCustomerId()) && context.getSubmitterId() != null) {
                crmCustomerBaseService.updateEcommerceOrderTransactionStatus(context.getCustomerId(), context.getOrderId(),
                        context.getOrderType(), context.getSubmitterId());
            }
            return;
        }
        BizEcommerceOrderBase oldBase = listLogBase(current);
        int rows = bizEcommerceOrderBaseMapper.update(null, new LambdaUpdateWrapper<BizEcommerceOrderBase>()
                .set(BizEcommerceOrderBase::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .set(BizEcommerceOrderBase::getFlowStatus, context.getFlowStatus())
                .set(BizEcommerceOrderBase::getIsTemp, Boolean.FALSE)
                .set(BizEcommerceOrderBase::getSubmitDate, context.getSubmitDate())
                .set(BizEcommerceOrderBase::getOutboundStatus, BizOrderOutboundStatusEnum.UN_OUTBOUND.getValue())
                .set(BizEcommerceOrderBase::getOutboundBillId, context.getOutboundBillId())
                .set(BizEcommerceOrderBase::getOutboundBillCode, context.getOutboundBillCode())
                .eq(BizEcommerceOrderBase::getOrderId, context.getOrderId())
                .isNull(BizEcommerceOrderBase::getOutboundBillId));
        if (rows != 1) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        BizEcommerceOrderBase newBase = listLogBase(bizEcommerceOrderBaseMapper.selectById(context.getOrderId()));
        orderListLogService.recordListChange(oldBase, newBase, BizOrderOperateTypeEnum.SUBMIT);
        orderLogService.recordOperationLog(newBase, BizEcommerceOrderLogActionEnum.SUBMIT);
        // 散客单未关联客户，无成交状态可回写，跳过客户更新避免 CRM ES 切面对空客户 NPE
        if (JHLongUtil.isNotNullOrZero(context.getCustomerId())) {
            crmCustomerBaseService.updateEcommerceOrderTransactionStatus(context.getCustomerId(), context.getOrderId(),
                    context.getOrderType(), context.getSubmitterId());
        }
    }

    /**
     * 幂等命中但审批状态与提交冻结值不一致（订单状态被出库单提交链路抢先写入）时，
     * 补写提交事务内冻结的审计字段，避免审核状态遗留在未提交。
     *
     * @param current 订单当前数据
     * @param context 登记时冻结的上下文
     */
    private void healFrozenAuditFields(BizEcommerceOrderBase current, EcommerceOrderReservationContext context) {
        if (Objects.equals(current.getFlowStatus(), context.getFlowStatus())) {
            return;
        }
        bizEcommerceOrderBaseMapper.update(null, new LambdaUpdateWrapper<BizEcommerceOrderBase>()
                .set(BizEcommerceOrderBase::getFlowStatus, context.getFlowStatus())
                .set(BizEcommerceOrderBase::getIsTemp, Boolean.FALSE)
                .set(BizEcommerceOrderBase::getSubmitDate, context.getSubmitDate())
                .eq(BizEcommerceOrderBase::getOrderId, context.getOrderId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handle(SagaInstance saga, SagaStep step, String errorCode, String errorMessage) {
        EcommerceOrderReservationContext context = context(saga.getOldStatePayload());
        BizEcommerceOrderBase order = bizEcommerceOrderBaseMapper.selectById(context.getOrderId());
        if (order != null && Objects.equals(order.getOutboundBillId(), context.getOutboundBillId())) {
            throw new IllegalStateException("动作 24 明确失败时订单已关联出库单，禁止清理");
        }
        if (order != null) {
            Integer failedFlowStatus = Objects.equals(context.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())
                    ? PcsFlowStateEnum.AGREED.getCode() : PcsFlowStateEnum.NONE_COMMIT.getCode();
            bizEcommerceOrderBaseMapper.update(null, new LambdaUpdateWrapper<BizEcommerceOrderBase>()
                    .set(BizEcommerceOrderBase::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .set(BizEcommerceOrderBase::getFlowStatus, failedFlowStatus)
                    .set(BizEcommerceOrderBase::getSubmitDate, null)
                    .set(BizEcommerceOrderBase::getSubmitDateRate, null)
                    .eq(BizEcommerceOrderBase::getOrderId, context.getOrderId())
                    .isNull(BizEcommerceOrderBase::getOutboundBillId));
            orderAmountService.refreshBaseCurrencyAmounts(context.getOrderId(), order.getCurrencyName(), null, null);
        }
        outboundProductSkuService.removeByOutboundId(context.getOutboundBillId());
        outboundProductService.removeByOutboundId(context.getOutboundBillId());
        outboundTransportService.removeByOutboundId(context.getOutboundBillId());
        orderTraceService.delete(context.getOutboundBillId());
        outboundMapper.delete(new LambdaQueryWrapper<BizEcommerceOutboundBase>()
                .eq(BizEcommerceOutboundBase::getBillId, context.getOutboundBillId())
                .eq(BizEcommerceOutboundBase::getSourceBillId, context.getOrderId()));
        log.warn(REJECTED_LOG,
                saga.getId(), context.getOrderId(), context.getOutboundBillId(), errorCode, errorMessage);
    }

    private EcommerceOrderReservationContext context(String payload) {
        EcommerceOrderReservationContext context = JSON.parseObject(
                payload, EcommerceOrderReservationContext.class);
        if (context == null || context.getOrderId() == null || context.getOutboundBillId() == null) {
            throw new IllegalStateException("电商订单占用 Saga 上下文不完整");
        }
        return context;
    }

    private BizEcommerceOrderBase listLogBase(BizEcommerceOrderBase source) {
        if (source == null) {
            return null;
        }
        BizEcommerceOrderBase result = new BizEcommerceOrderBase();
        result.setOrderId(source.getOrderId());
        result.setOrderCode(source.getOrderCode());
        result.setOrderType(source.getOrderType());
        result.setOrderStatus(source.getOrderStatus());
        return result;
    }

}
