package com.huake.erp.business.service.wms;

import cn.hutool.crypto.digest.DigestUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.api.dto.CostResultSyncReqDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmRespDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.service.WmsReturnOutboundDeliveryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 供应退货出库成本结转 Saga 步骤处理器。
 *
 * <p>只负责把 Saga 固化数据还原为业务参数，调用出库成本结转能力，并把动作 21 报文
 * 交回通用步骤服务固化；不处理租约、重试或状态机。动作 21 报文已固化时校验摘要后
 * 跳过重复结转，恢复重试不会重复计算成本。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class ReturnOutboundCostSettlementSagaHandler implements SagaStepHandler {

    private static final int COST_SYNC_STEP_NO = 3;

    /**
     * 成本结转步骤路由键。
     */
    public static final String HANDLER_KEY = "RETURN_OUTBOUND_COST_SETTLEMENT";

    @Resource
    private SagaStepService sagaStepService;

    @Resource
    private WmsReturnOutboundDeliveryService returnOutboundDeliveryService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        ReturnOutboundConfirmDispatchContext context = JSON.parseObject(
                step.getHandlerPayload(), ReturnOutboundConfirmDispatchContext.class);
        SagaStep outboundStep = sagaStepService.requireSucceededDependency(step);
        SagaStep costSyncStep = sagaStepService.getForwardStep(saga.getId(), COST_SYNC_STEP_NO);
        if (costSyncStep != null && costSyncStep.getRequestPayload() != null) {
            if (costSyncStep.getRequestDigest() == null
                    || !DigestUtil.sha256Hex(costSyncStep.getRequestPayload()).equals(costSyncStep.getRequestDigest())) {
                throw new IllegalStateException("供应退货出库成本同步报文摘要不一致，sagaId=" + saga.getId());
            }
            log.info("供应退货出库成本同步报文已固化，跳过重复结转，sagaId={}，operationId={}",
                    saga.getId(), costSyncStep.getOperationId());
            return;
        }
        PickAndOutboundConfirmRespDto response = JSON.parseObject(
                outboundStep.getResultPayload(), PickAndOutboundConfirmRespDto.class);
        WarehouseOperationReqDto<CostResultSyncReqDto> costSyncRequest = returnOutboundDeliveryService
                .settleSupplyReturnOutboundCost(context, outboundStep.getOperationId(), response);
        sagaStepService.bindRemoteRequest(saga.getId(), COST_SYNC_STEP_NO,
                WmsActionTypeEnum.COST_SYNC.getActionType(), costSyncRequest);
        log.info("供应退货出库成本结转 Saga 步骤已完成，sagaId={}，outboundBillId={}",
                saga.getId(), context.getOutboundBillId());
    }
}
