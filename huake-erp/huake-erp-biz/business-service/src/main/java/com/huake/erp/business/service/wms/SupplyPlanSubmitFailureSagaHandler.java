package com.huake.erp.business.service.wms;

import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.saga.SagaFailureHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/** WMS 明确拒绝且未产生库存事实时，恢复未完成状态，由底座关闭失败任务、释放门禁。 */
@Slf4j
@Service
public class SupplyPlanSubmitFailureSagaHandler implements SagaFailureHandler {
    public static final String HANDLER_KEY = "SUPPLY_PLAN_SUBMIT_FAILURE";
    @Resource
    private BizSupplyPlanService supplyPlanService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void handle(SagaInstance saga, SagaStep step, String errorCode, String errorMessage) {
        supplyPlanService.rejectSubmissionAfterReserve(saga.getBusinessId(), saga.getOrgId());
        log.warn("供货计划占用被明确拒绝，恢复未完成供修正重提，planId={}，operationId={}，errorCode={}，errorMessage={}",
                saga.getBusinessId(), step.getOperationId(), errorCode, errorMessage);
    }
}
