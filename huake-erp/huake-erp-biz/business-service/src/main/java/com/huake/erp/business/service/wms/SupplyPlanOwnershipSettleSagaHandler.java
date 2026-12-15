package com.huake.erp.business.service.wms;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.api.dto.SalesInventoryCommitmentAdjustRespDto;
import com.huake.erp.wms.service.inv.WmsInventoryCostOrchestrationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 供货计划销售库存承诺调整归属成本结转 Saga 步骤处理器。
 *
 * <p>承诺调整远程步骤成功后，从冻结回执中还原专项归属变更事实，按原操作号执行
 * 专项成本转公共成本的双账结转。结转服务按操作号与变更键幂等，本步骤失败时
 * 只重试成本结转，不会再次发送承诺调整请求。</p>
 *
 * @author 杨海生
 * @since 2026-08-27
 */
@Slf4j
@Service
public class SupplyPlanOwnershipSettleSagaHandler implements SagaStepHandler {

    /**
     * 归属成本结转本地步骤路由键。
     */
    public static final String HANDLER_KEY = "SUPPLY_PLAN_OWNERSHIP_SETTLE";

    @Resource
    private SagaStepService sagaStepService;

    @Resource
    private WmsInventoryCostOrchestrationService inventoryCostOrchestrationService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        // 1. 取已成功的承诺调整远程步骤，还原其操作号与冻结回执。
        SagaStep dependency = sagaStepService.requireSucceededDependency(step);
        SalesInventoryCommitmentAdjustRespDto response = JSON.parseObject(
                dependency.getResultPayload(), SalesInventoryCommitmentAdjustRespDto.class);
        if (response == null || response.getOwnershipChanges() == null) {
            log.error("供货计划承诺调整回执缺失，无法结转归属成本，sagaId={}，operationId={}",
                    saga.getId(), dependency.getOperationId());
            throw new IllegalStateException("Supply plan commitment adjust response missing ownership changes");
        }
        // 2. 按原操作号幂等结转专项归属成本；失败仅重试本地结转，不再调用 WMS。
        inventoryCostOrchestrationService.settleOwnershipTransfers(
                dependency.getOperationId(), response.getOwnershipChanges());
        log.info("供货计划承诺调整归属成本已结转，sagaId={}，operationId={}，changeCount={}",
                saga.getId(), dependency.getOperationId(), response.getOwnershipChanges().size());
    }
}
