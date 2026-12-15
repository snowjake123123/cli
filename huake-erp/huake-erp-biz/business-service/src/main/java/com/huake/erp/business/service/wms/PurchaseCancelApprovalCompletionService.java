package com.huake.erp.business.service.wms;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 采购取消审核在途关闭完成处理器：WMS 在途全部关闭后落取消审核本地状态。
 *
 * <p>WMS 关闭成功前不写取消审核最终状态；本步骤把审核状态回退为未提交并清空提交
 * 时间，与关闭结果在同一 Saga 内最终一致。重试幂等：状态已回退时更新条件自然失效。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class PurchaseCancelApprovalCompletionService implements SagaStepHandler {

    /**
     * 取消审核完成处理器路由键。
     */
    public static final String COMPLETION_HANDLER_KEY = "PURCHASE_CANCEL_APPROVAL_FINISH";

    @Resource
    private BizPurchaseOrderService purchaseOrderService;

    @Override
    public String handlerKey() {
        return COMPLETION_HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        PurchaseTransitCloseContext context = JSON.parseObject(step.getHandlerPayload(),
                PurchaseTransitCloseContext.class);
        purchaseOrderService.finishCancelApproval(context.getMasterOrderId(), context.getOperateUserId());
        log.info("采购取消审核在途关闭 Saga 已完成本地回退，sagaId={}，masterOrderId={}",
                saga.getId(), context.getMasterOrderId());
    }
}
