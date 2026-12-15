package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.internal.model.OtherOutboundSagaContext;
import com.huake.erp.saga.SagaStepHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 盘亏其它出库 ERP 完成处理器。
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class OtherOutboundFinishSagaHandler implements SagaStepHandler {

    /** 处理器路由键。 */
    public static final String HANDLER_KEY = "OTHER_OUTBOUND_FINISH";

    @Resource
    private OtherOutboundSagaService sagaService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * CAS 完成其它出库单。
     */
    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        OtherOutboundSagaContext context = JSON.parseObject(step.getHandlerPayload(),
                OtherOutboundSagaContext.class);
        sagaService.complete(context);
        log.info("其它出库 ERP 完成，sagaId={}，otherId={}", saga.getId(),
                context.getOrder().getOtherId());
    }
}
