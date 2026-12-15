package com.huake.erp.pm.service.wms;

import cn.hutool.crypto.digest.DigestUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.api.dto.CostResultSyncReqDto;
import com.huake.erp.wms.api.dto.ShipmentConfirmReqDto;
import com.huake.erp.wms.api.dto.ShipmentConfirmRespDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 委外发料成本结转 Saga 步骤处理器。
 *
 * <p>动作 9 成功后只负责结转 ERP 双账成本并把动作 21 报文交回通用步骤服务固化；
 * 不处理租约、重试或状态机，也不得在本地事务内直调 WMS 动作 21。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class OutsourcingOutboundCostSettlementSagaHandler implements SagaStepHandler {

    /**
     * 成本结转步骤路由键。
     */
    public static final String HANDLER_KEY = "OUTSOURCING_OUTBOUND_COST_SETTLEMENT";

    /**
     * 动作 21 成本同步步骤号。
     */
    private static final int COST_SYNC_STEP_NO = 3;

    @Resource
    private SagaStepService sagaStepService;

    @Resource
    private OutsourcingOutboundWmsService outsourcingOutboundWmsService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        // 1. 还原登记事务固化的完成上下文与动作 9 成功回执。
        OutsourcingOutboundSagaContext context = JSON.parseObject(
                step.getHandlerPayload(), OutsourcingOutboundSagaContext.class);
        SagaStep outboundStep = sagaStepService.requireSucceededDependency(step);
        // 2. 动作 21 报文已固化时跳过重复结转，保证本地步骤重试幂等。
        SagaStep costSyncStep = sagaStepService.getForwardStep(saga.getId(), COST_SYNC_STEP_NO);
        if (costSyncStep != null && costSyncStep.getRequestPayload() != null) {
            if (costSyncStep.getRequestDigest() == null
                    || !DigestUtil.sha256Hex(costSyncStep.getRequestPayload())
                            .equals(costSyncStep.getRequestDigest())) {
                throw new IllegalStateException("委外发料成本同步报文摘要不一致，sagaId=" + saga.getId());
            }
            log.info("委外发料成本同步报文已固化，跳过重复结转，sagaId={}，operationId={}",
                    saga.getId(), costSyncStep.getOperationId());
            return;
        }
        // 3. 校验出库回执、结转双账成本，并把动作 21 请求固化到步骤 3。
        WarehouseOperationReqDto<ShipmentConfirmReqDto> request = shipmentRequestOf(outboundStep);
        ShipmentConfirmRespDto response = JSON.parseObject(
                outboundStep.getResultPayload(), ShipmentConfirmRespDto.class);
        WarehouseOperationReqDto<CostResultSyncReqDto> costSyncRequest =
                outsourcingOutboundWmsService.settleCostForSync(
                        context, outboundStep.getOperationId(), request, response);
        sagaStepService.bindRemoteRequest(saga.getId(), COST_SYNC_STEP_NO,
                WmsActionTypeEnum.COST_SYNC.getActionType(), costSyncRequest);
        log.info("委外发料成本结转 Saga 步骤已完成，sagaId={}，outboundId={}",
                saga.getId(), context.getOutboundId());
    }

    /**
     * 从固化报文还原动作 9 请求。
     */
    private WarehouseOperationReqDto<ShipmentConfirmReqDto> shipmentRequestOf(SagaStep step) {
        WarehouseOperationReqDto<JSONObject> parsed = JSON.parseObject(
                step.getRequestPayload(), WarehouseOperationReqDto.class);
        WarehouseOperationReqDto<ShipmentConfirmReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId(parsed.getOperationId());
        request.setOrgId(parsed.getOrgId());
        request.setEffectiveAt(parsed.getEffectiveAt());
        request.setData(parsed.getData().toJavaObject(ShipmentConfirmReqDto.class));
        return request;
    }
}
