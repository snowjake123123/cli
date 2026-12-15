package com.huake.erp.business.service.change;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.internal.model.SaleChangeQuantitySagaContext;
import com.huake.erp.business.service.BizFactoryInvoiceOrderService;
import com.huake.erp.business.util.BizSourceOrderLockUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.dao.WmsEntryBaseMapper;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.workflow.util.process.ProcessOperation;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 销售减量执行前，取消受影响的未完成工厂发货单审批，再删除这些工厂单；已完成工厂单保留。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class SaleChangeFactoryPrepareSagaHandler implements SagaStepHandler {

    /**
     * 用于选择“销售变更前取消工厂发货单审批”处理步骤的标识。
     */
    public static final String HANDLER_KEY = "SALE_CHANGE_FACTORY_PREPARE";

    @Resource
    private BizFactoryInvoiceOrderService factoryService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private BizSaleChangeQuantityGateService gateService;
    @Resource
    private WmsEntryBaseMapper entryMapper;
    @Resource
    private SaleChangeFulfillmentPrepareSagaHandler fulfillmentPrepare;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        SaleChangeQuantitySagaContext context = JSON.parseObject(step.getHandlerPayload(), SaleChangeQuantitySagaContext.class);
        BizSourceOrderLockUtil.executeWithSourceLocks(List.of(saga.getRootBusinessId()), () -> prepare(saga, context));
    }

    /**
     * 失败重试时先查询审批结果，已取消的流程不再取消；已完成工厂发货单禁止修改。
     */
    private void prepare(SagaInstance saga, SaleChangeQuantitySagaContext context) {
        gateService.rejectOriginalTasks(saga.getBusinessType(), saga.getRootBusinessId(), context.execution().facts(), saga.getId());
        List<Long> ids = context.execution().factoryIds();
        List<BizFactoryInvoiceOrder> current = factoryService.listByIds(ids);
        Map<Long, BizFactoryInvoiceOrder> frozen = context.execution().facts().supply().factories().stream()
                .collect(Collectors.toMap(BizFactoryInvoiceOrder::getNoticeId, Function.identity()));
        for (BizFactoryInvoiceOrder factory : current) {
            BizFactoryInvoiceOrder original = frozen.get(factory.getNoticeId());
            if (original == null || !Objects.equals(original.getSourceOrderId(), factory.getSourceOrderId())
                    || Objects.equals(factory.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                throw inconsistent(factory.getNoticeId(), "工厂来源或完成事实已变化");
            }
        }
        List<Long> pending = ids.stream().filter(id -> frozen.get(id) != null
                && Objects.equals(frozen.get(id).getFlowState(), PcsFlowStateEnum.PENDING.getCode())).toList();
        fulfillmentPrepare.cancelPending(pending);
        Map<Long, Integer> states = processOperation.getFlowStateMap(ids);
        for (Long id : ids) {
            Integer state = states.get(id);
            if (state != null && (PcsFlowStateEnum.agree(state) || Objects.equals(state, PcsFlowStateEnum.PENDING.getCode()))) {
                throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
            }
            if (state == null && frozen.get(id) != null
                    && Objects.equals(frozen.get(id).getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
                throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
            }
        }
        if (!factoryService.deleteForSaleQuantity(current.stream().map(BizFactoryInvoiceOrder::getNoticeId).toList()).isSuccess()) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
        if (entryMapper.selectCount(new LambdaQueryWrapper<WmsEntryBase>().in(WmsEntryBase::getNoticeId, ids)
                .ne(WmsEntryBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())) > 0) {
            throw inconsistent(context.changeId(), "工厂活动绑定尚未解除");
        }
        log.info("销售变更涉及的未完成工厂发货单及其入库绑定清理完成，changeId={}，factoryCount={}", context.changeId(), ids.size());
    }

    private ServiceException inconsistent(Object id, String reason) {
        ServiceException exception = new ServiceException(CommonErrorCode.OPERATION_ERROR);
        exception.initCause(new IllegalStateException("销售变更处理异常，id=" + id + "，reason=" + reason));
        return exception;
    }
}
