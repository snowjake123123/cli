package com.huake.erp.pm.service.wms;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.pm.service.PmOutsourcingPackingBaseService;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 委外拣配确认拣货后的 ERP 完成步骤处理器。
 *
 * <p>动作 7 已成功后只执行本地状态完成事务；失败恢复不会再次调用 WMS 确认拣货。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class OutsourcingPackingFinishSagaHandler implements SagaStepHandler {

    /**
     * 委外拣配完成步骤路由键。
     */
    public static final String HANDLER_KEY = "OUTSOURCING_PACKING_FINISH";

    @Resource
    private PmOutsourcingPackingBaseService outsourcingPackingBaseService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 完成委外拣配单状态收尾。
     *
     * @param saga 所属 Saga 实例
     * @param step 当前本地步骤
     */
    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        OutsourcingPackingSagaContext context = JSON.parseObject(
                step.getHandlerPayload(), OutsourcingPackingSagaContext.class);
        outsourcingPackingBaseService.finishApproved(context);
        log.info("委外拣配 ERP 完成步骤已完成，sagaId={}，orderId={}",
                saga.getId(), context.getOrderId());
    }
}
