package com.huake.erp.business.service.wms;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.business.service.wms.model.SupplyPlanSubmitContext;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

/** 库存占用成功后才执行供货计划数量回填、状态推进、下游生成和拆单。 */
@Service
public class SupplyPlanSubmitCompletionSagaHandler implements SagaStepHandler {
    public static final String HANDLER_KEY = "SUPPLY_PLAN_SUBMIT_COMPLETION";
    @Resource
    private SagaStepService sagaStepService;
    @Resource
    private BizSupplyPlanService supplyPlanService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        sagaStepService.requireSucceededDependency(step);
        SupplyPlanSubmitContext context = JSON.parseObject(step.getHandlerPayload(), SupplyPlanSubmitContext.class);
        if (context == null || !Objects.equals(context.getPlanId(), saga.getBusinessId())
                || !Objects.equals(context.getOrgId(), saga.getOrgId())) {
            throw new IllegalStateException("供货计划提交完成上下文与 Saga 身份不一致");
        }
        supplyPlanService.completeSubmissionAfterReserve(context);
    }
}
