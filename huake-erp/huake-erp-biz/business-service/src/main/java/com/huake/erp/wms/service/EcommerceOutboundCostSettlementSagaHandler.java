package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import cn.hutool.crypto.digest.DigestUtil;
import com.huake.erp.wms.api.dto.CostResultSyncReqDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmReqDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmRespDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.internal.model.EcommerceOutboundSagaContext;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 电商出库成本结转 Saga 步骤处理器。
 *
 * <p>只负责把 Saga 固化数据还原为业务参数，调用电商出库成本能力，并把动作 21 报文
 * 交回通用步骤服务固化；不处理租约、重试或状态机。</p>
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Slf4j
@Service
public class EcommerceOutboundCostSettlementSagaHandler implements SagaStepHandler {

    private static final int COST_SYNC_STEP_NO = 3;

    /** 成本结转步骤路由键。 */
    public static final String HANDLER_KEY = "ECOMMERCE_OUTBOUND_COST_SETTLEMENT";

    @Resource
    private SagaStepService sagaStepService;

    @Resource
    private WmsEcommerceOutboundDeliveryService outboundDeliveryService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        EcommerceOutboundSagaContext context = JSON.parseObject(
                step.getHandlerPayload(), EcommerceOutboundSagaContext.class);
        SagaStep outboundStep = sagaStepService.requireSucceededDependency(step);
        SagaStep costSyncStep = sagaStepService.getForwardStep(saga.getId(), COST_SYNC_STEP_NO);
        if (costSyncStep != null && costSyncStep.getRequestPayload() != null) {
            if (costSyncStep.getRequestDigest() == null
                    || !DigestUtil.sha256Hex(costSyncStep.getRequestPayload()).equals(costSyncStep.getRequestDigest())) {
                throw new IllegalStateException("电商出库成本同步报文摘要不一致，sagaId=" + saga.getId());
            }
            log.info("电商出库成本同步报文已固化，跳过重复结转，sagaId={}，operationId={}",
                    saga.getId(), costSyncStep.getOperationId());
            return;
        }
        WarehouseOperationReqDto<PickAndOutboundConfirmReqDto> request = outboundRequestOf(outboundStep);
        PickAndOutboundConfirmRespDto response = JSON.parseObject(
                outboundStep.getResultPayload(), PickAndOutboundConfirmRespDto.class);
        WarehouseOperationReqDto<CostResultSyncReqDto> costSyncRequest = outboundDeliveryService
                .settleEcommerceOutboundCost(context, outboundStep.getOperationId(), request, response);
        sagaStepService.bindRemoteRequest(saga.getId(), COST_SYNC_STEP_NO,
                WmsActionTypeEnum.COST_SYNC.getActionType(), costSyncRequest);
        log.info("电商出库成本结转 Saga 步骤已完成，sagaId={}，outboundBillId={}",
                saga.getId(), context.getOutboundBillId());
    }

    /**
     * 从固化报文还原动作 14 请求。
     */
    private WarehouseOperationReqDto<PickAndOutboundConfirmReqDto> outboundRequestOf(SagaStep step) {
        WarehouseOperationReqDto<JSONObject> parsed = JSON.parseObject(
                step.getRequestPayload(), WarehouseOperationReqDto.class);
        WarehouseOperationReqDto<PickAndOutboundConfirmReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId(parsed.getOperationId());
        request.setOrgId(parsed.getOrgId());
        request.setEffectiveAt(parsed.getEffectiveAt());
        request.setData(parsed.getData().toJavaObject(PickAndOutboundConfirmReqDto.class));
        return request;
    }
}
