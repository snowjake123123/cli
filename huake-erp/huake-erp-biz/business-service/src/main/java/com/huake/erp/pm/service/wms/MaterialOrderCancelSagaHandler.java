package com.huake.erp.pm.service.wms;

import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

/**
 * 在 Saga 本地步骤事务中推进生产、委外整链作废。
 *
 * @author kimi0614
 * @since 2026-11-03
 */
@Slf4j
@Service
public class MaterialOrderCancelSagaHandler implements SagaStepHandler {

    /**
     * 整链作废本地步骤路由。
     */
    public static final String HANDLER_KEY = "MATERIAL_ORDER_CANCEL";

    private final ObjectProvider<MaterialOrderCancelService> cancelService;

    /**
     * 延迟获取业务服务，避免 Saga 注册表与登记服务形成构造依赖环。
     *
     * @param cancelService 整链作废服务提供者
     */
    public MaterialOrderCancelSagaHandler(ObjectProvider<MaterialOrderCancelService> cancelService) {
        this.cancelService = cancelService;
    }

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        cancelService.getObject().advance(saga, step);
    }
}
