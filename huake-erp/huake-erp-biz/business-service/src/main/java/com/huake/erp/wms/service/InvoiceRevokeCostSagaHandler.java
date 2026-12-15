package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.wms.api.dto.SalesInventoryRevokeRespDto;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.internal.model.InvoiceRevokeSagaContext;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 普通销售出运计划撤回成本恢复处理器。
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class InvoiceRevokeCostSagaHandler implements SagaStepHandler {

    /** 普通销售撤回成本步骤路由键。 */
    public static final String HANDLER_KEY = "INVOICE_REVOKE_COST";

    @Resource
    private SagaStepService sagaStepService;

    @Resource
    private WmsInvoiceAllocationSupport allocationSupport;

    @Resource
    private InvoiceOutboundQuantityRecordService quantityRecords;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 按动作 40 成功事实执行出库成本逆向和专项成本归属转换。
     *
     * @param saga 所属 Saga 实例
     * @param step 当前本地步骤
     */
    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        InvoiceRevokeSagaContext context = JSON.parseObject(
                step.getHandlerPayload(), InvoiceRevokeSagaContext.class);
        SagaStep remoteStep = sagaStepService.requireSucceededDependency(step);
        SalesInventoryRevokeRespDto response = JSON.parseObject(
                remoteStep.getResultPayload(), SalesInventoryRevokeRespDto.class);
        allocationSupport.settleInvoiceRevokeCost(context, remoteStep.getOperationId(), response);
        quantityRecords.reverse(remoteStep);
        log.info("普通销售撤回成本步骤已完成，sagaId={}，invoiceId={}，operationId={}",
                saga.getId(), context.getRootInvoiceId(), remoteStep.getOperationId());
    }
}
