package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 调拨入库提交派发完成处理器：WMS 确认实收并冲减调拨在途生效后，
 * 按登记快照 CAS 更新调拨入库单为完成。
 *
 * <p>完成动作与派发组终态在同一个 REQUIRES_NEW 事务中提交，恢复任务重试不会重复更新。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class TransferInSubmitCompletionService implements SagaStepHandler {

    /**
     * 完成处理器路由键。
     */
    public static final String HANDLER_KEY = "TRANSFER_IN_SUBMIT";

    @Resource
    private WmsTransferInOrderService transferInOrderService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        TransferInSubmitContext context = contextOf(step);
        // 按登记时固化的提交前状态 CAS 更新为完成
        transferInOrderService.completeSubmit(context);
        log.info("调拨入库提交 Saga 步骤已完成，sagaId={}，inOrderId={}",
                saga.getId(), context.getInOrderId());
    }

    /**
     * 解析登记事务固化的完成上下文。
     */
    private TransferInSubmitContext contextOf(SagaStep step) {
        return JSON.parseObject(step.getHandlerPayload(), TransferInSubmitContext.class);
    }
}
