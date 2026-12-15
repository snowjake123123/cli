package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.internal.model.OtherOutboundSagaContext;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 盘亏其它出库成本结转 Saga 处理器。
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class OtherOutboundCostSagaHandler implements SagaStepHandler {

    /** 处理器路由键。 */
    public static final String HANDLER_KEY = "OTHER_OUTBOUND_COST_SETTLEMENT";

    @Resource
    private SagaStepService sagaStepService;

    @Resource
    private WmsOtherOutOperationService operationService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 结转成本并固化动作 21 请求。
     */
    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        OtherOutboundSagaContext context = JSON.parseObject(step.getHandlerPayload(),
                OtherOutboundSagaContext.class);
        WmsOtherOutOperationService.CostSyncContext result = operationService
                .settleOtherOutboundCostForSaga(context.getOrder(), context.getProducts(), context.getOperationId());
        sagaStepService.bindRemoteRequest(saga.getId(), 3, WmsActionTypeEnum.COST_SYNC.getActionType(),
                result.request());
        log.info("其它出库成本结转完成，sagaId={}，otherId={}", saga.getId(),
                context.getOrder().getOtherId());
    }
}
