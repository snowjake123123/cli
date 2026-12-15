package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.internal.model.PackingPickSagaContext;
import com.huake.erp.saga.SagaStepHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 拣配包装单确认拣货后的 ERP 完成步骤处理器。
 *
 * <p>动作 7 已成功后只执行本地业务完成事务；失败恢复不会再次调用 WMS 确认拣货。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class PackingPickFinishSagaHandler implements SagaStepHandler {

    /**
     * 拣配确认拣货完成步骤路由键。
     */
    public static final String HANDLER_KEY = "PACKING_PICK_FINISH";

    @Resource
    private WmsPackingBaseService packingBaseService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 完成拣配包装单及其 ERP 下游业务。
     *
     * @param saga 所属 Saga 实例
     * @param step 当前本地步骤
     */
    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        PackingPickSagaContext context = JSON.parseObject(
                step.getHandlerPayload(), PackingPickSagaContext.class);
        packingBaseService.completePackingPickSaga(context);
        log.info("拣配包装单 ERP 完成步骤已完成，sagaId={}，packingId={}",
                saga.getId(), context.getPackingId());
    }
}
