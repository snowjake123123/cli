package com.huake.erp.wms.service;

import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 调拨提交动作 35 完成处理器：无审核配置时在占用分配成功后登记出库链路。
 *
 * @author 杨海生
 * @since 2026-08-26
 */
@Slf4j
@Service
public class TransferOutAllocationCompletionService implements SagaStepHandler {

    /**
     * 调拨占用分配完成处理器路由键。
     */
    public static final String HANDLER_KEY = "TRANSFER_OUT_ALLOCATION_COMPLETION";

    @Resource
    private WmsTransferOutOrderService transferOutOrderService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        Long orderId = Long.valueOf(step.getHandlerPayload());
        transferOutOrderService.dispatchAfterAllocation(orderId);
        log.info("调拨占用分配完成后已登记出库链路，sagaId={}，orderId={}", saga.getId(), orderId);
    }
}
