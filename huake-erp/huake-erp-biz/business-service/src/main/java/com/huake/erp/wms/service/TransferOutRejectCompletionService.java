package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 调拨出库驳回派发完成处理器：WMS 取消分配与释放占用全部生效后，
 * 按登记快照 CAS 回落调拨出库单审批与单据状态。
 *
 * <p>完成动作与派发组终态在同一个 REQUIRES_NEW 事务中提交，恢复任务重试不会重复更新。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class TransferOutRejectCompletionService implements SagaStepHandler {

    /**
     * 完成处理器路由键。
     */
    public static final String HANDLER_KEY = "TRANSFER_OUT_REJECT";

    @Resource
    private WmsTransferOutOrderService transferOutOrderService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        TransferOutReverseContext context = contextOf(step);
        // 按登记时固化的驳回前状态 CAS 回落为已驳回
        transferOutOrderService.completeReject(context);
        log.info("调拨出库驳回 Saga 步骤已完成，sagaId={}，orderId={}",
                saga.getId(), context.getOrderId());
    }

    /**
     * 解析登记事务固化的完成上下文。
     */
    private TransferOutReverseContext contextOf(SagaStep step) {
        return JSON.parseObject(step.getHandlerPayload(), TransferOutReverseContext.class);
    }
}
