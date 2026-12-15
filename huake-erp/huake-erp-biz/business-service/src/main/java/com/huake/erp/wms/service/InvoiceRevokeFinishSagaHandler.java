package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.internal.model.InvoiceRevokeSagaContext;
import com.huake.erp.wms.service.cancel.WmsInvoiceCancelService;
import com.huake.erp.saga.SagaStepHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 普通销售出运计划撤回最终完成处理器。
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class InvoiceRevokeFinishSagaHandler implements SagaStepHandler {

    /** 普通销售撤回完成步骤路由键。 */
    public static final String HANDLER_KEY = "INVOICE_REVOKE_FINISH";

    @Resource
    private WmsInvoiceCancelService invoiceCancelService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 在动作 40 和成本步骤成功后完成 ERP 单据撤回。
     *
     * @param saga 所属 Saga 实例
     * @param step 当前本地步骤
     */
    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        InvoiceRevokeSagaContext context = JSON.parseObject(
                step.getHandlerPayload(), InvoiceRevokeSagaContext.class);
        invoiceCancelService.completeRevokeSaga(context, saga.getId());
        log.info("普通销售撤回最终步骤已完成，sagaId={}，invoiceId={}",
                saga.getId(), context.getRootInvoiceId());
    }
}
