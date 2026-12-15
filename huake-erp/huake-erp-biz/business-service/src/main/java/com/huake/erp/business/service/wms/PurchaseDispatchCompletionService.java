package com.huake.erp.business.service.wms;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.service.WmsEntryBaseService;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.wms.vo.req.WmsTransferOrderVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 采购提交派发完成处理器：WMS 在途全部形成后按冻结子单列表生成入库单。
 *
 * <p>完成动作与派发组终态在同一个 REQUIRES_NEW 事务中提交，恢复任务重试不会重复生成入库单；
 * 子单列表取准备事务固化的上下文，不从当前单据状态重新推断。</p>
 *
 * @author 杨海生
 * @since 2026-08-18
 */
@Slf4j
@Service
public class PurchaseDispatchCompletionService implements SagaStepHandler {

    @Resource
    private WmsEntryBaseService wmsEntryBaseService;

    @Override
    public String handlerKey() {
        return PurchaseInTransitDispatchService.COMPLETION_HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        PurchaseDispatchContext context = contextOf(step);
        // 按准备事务冻结的子单列表逐单生成入库单，重复执行由完成事务原子性阻断
        for (Long childOrderId : context.getChildOrderIds()) {
            wmsEntryBaseService.transferEntryOrder(new WmsTransferOrderVo(childOrderId,
                    BizSourceBillTypeEnum.PURCHASE_ORDER.getValue()));
        }
        log.info("采购提交 Saga 步骤已生成入库单，sagaId={}，masterOrderId={}，childCount={}",
                saga.getId(), context.getMasterOrderId(), context.getChildOrderIds().size());
    }

    /**
     * 解析准备事务固化的完成上下文。
     */
    private PurchaseDispatchContext contextOf(SagaStep step) {
        return JSON.parseObject(step.getHandlerPayload(), PurchaseDispatchContext.class);
    }
}
