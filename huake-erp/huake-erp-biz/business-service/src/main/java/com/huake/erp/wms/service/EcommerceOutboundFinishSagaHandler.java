package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.wms.api.dto.CostResultSyncReqDto;
import com.huake.erp.wms.api.dto.CostResultSyncRespDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.internal.model.EcommerceOutboundSagaContext;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.wms.service.inv.WmsCostResultSyncService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 电商出库状态完成 Saga 步骤处理器。
 *
 * <p>动作 21 已成功后校验固化请求与回执，再调用电商业务能力完成出库单和来源订单状态。
 * 本步骤失败时只重试 ERP 状态回写，不会再次发送动作 21。</p>
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Slf4j
@Service
public class EcommerceOutboundFinishSagaHandler implements SagaStepHandler {

    /** 状态完成步骤路由键。 */
    public static final String HANDLER_KEY = "ECOMMERCE_OUTBOUND_FINISH";

    @Resource
    private SagaStepService sagaStepService;

    @Resource
    private WmsCostResultSyncService costResultSyncService;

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
        SagaStep costSyncStep = sagaStepService.requireSucceededDependency(step);
        WarehouseOperationReqDto<CostResultSyncReqDto> request = costSyncRequestOf(costSyncStep);
        CostResultSyncRespDto response = JSON.parseObject(
                costSyncStep.getResultPayload(), CostResultSyncRespDto.class);
        costResultSyncService.verifyResponse(request, response);
        outboundDeliveryService.completeEcommerceOutboundStatus(context);
        log.info("电商出库状态完成 Saga 步骤已完成，sagaId={}，outboundBillId={}",
                saga.getId(), context.getOutboundBillId());
    }

    /**
     * 从固化报文还原动作 21 请求。
     */
    private WarehouseOperationReqDto<CostResultSyncReqDto> costSyncRequestOf(SagaStep step) {
        WarehouseOperationReqDto<JSONObject> parsed = JSON.parseObject(
                step.getRequestPayload(), WarehouseOperationReqDto.class);
        WarehouseOperationReqDto<CostResultSyncReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId(parsed.getOperationId());
        request.setOrgId(parsed.getOrgId());
        request.setEffectiveAt(parsed.getEffectiveAt());
        request.setData(parsed.getData().toJavaObject(CostResultSyncReqDto.class));
        return request;
    }
}
