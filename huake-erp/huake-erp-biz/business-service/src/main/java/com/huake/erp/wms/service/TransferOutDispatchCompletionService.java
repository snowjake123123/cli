package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.SagaStepHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 调拨出库审核派发完成处理器：WMS 出库与在途全部生效后按登记快照完成单据状态与调拨入库单生成。
 *
 * <p>完成动作与派发组终态在同一个 REQUIRES_NEW 事务中提交，恢复任务重试不会重复更新或重复生成。</p>
 *
 * @author 杨海生
 * @since 2026-08-18
 */
@Slf4j
@Service
public class TransferOutDispatchCompletionService implements SagaStepHandler {

    /**
     * 完成处理器路由键。
     */
    public static final String HANDLER_KEY = "TRANSFER_OUT_APPROVE";

    @Resource
    private WmsTransferOutOrderService transferOutOrderService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        TransferOutDispatchContext context = contextOf(step);
        // 按登记时固化的审核前状态 CAS 更新并生成调拨入库单
        transferOutOrderService.completeApproval(context);
        log.info("调拨出库审核 Saga 步骤已完成，sagaId={}，orderId={}",
                saga.getId(), context.getOrderId());
    }

    /**
     * 解析登记事务固化的完成上下文。
     */
    private TransferOutDispatchContext contextOf(SagaStep step) {
        return JSON.parseObject(step.getHandlerPayload(), TransferOutDispatchContext.class);
    }
}
