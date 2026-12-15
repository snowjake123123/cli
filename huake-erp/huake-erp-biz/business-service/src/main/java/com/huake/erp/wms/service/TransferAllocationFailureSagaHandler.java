package com.huake.erp.wms.service;

import com.huake.erp.saga.SagaFailureHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 调拨提交动作 35 明确失败后的业务收尾处理器。
 *
 * @author 杨海生
 * @since 2026-08-26
 */
@Slf4j
@Service
public class TransferAllocationFailureSagaHandler implements SagaFailureHandler {

    /**
     * 调拨占用分配明确失败处理器路由键。
     */
    public static final String HANDLER_KEY = "TRANSFER_ALLOCATION_FAILURE";

    @Resource
    private WmsTransferOutOrderService transferOutOrderService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void handle(SagaInstance saga, SagaStep step, String errorCode, String errorMessage) {
        transferOutOrderService.completeAllocationFailure(saga.getBusinessId());
        log.warn("调拨提交占用分配被 WMS 明确拒绝，sagaId={}，orderId={}，operationId={}，errorCode={}，errorMessage={}",
                saga.getId(), saga.getBusinessId(), step.getOperationId(), errorCode, errorMessage);
    }
}
