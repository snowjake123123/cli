package com.huake.erp.pm.service.wms;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.pm.service.PmOutsourcingOutboundProcessService;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.api.dto.CostResultSyncReqDto;
import com.huake.erp.wms.api.dto.CostResultSyncRespDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.service.inv.WmsCostResultSyncService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 委外发料状态完成 Saga 步骤处理器。
 *
 * <p>动作 21 已成功后校验固化请求与回执，再完成委外出库单状态 CAS、发料单状态刷新
 * 和物流结算单生成。本步骤失败时只重试 ERP 状态回写，不会再次发送动作 21。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class OutsourcingOutboundFinishSagaHandler implements SagaStepHandler {

    /**
     * 状态完成步骤路由键。
     */
    public static final String HANDLER_KEY = "OUTSOURCING_OUTBOUND_FINISH";

    @Resource
    private SagaStepService sagaStepService;

    @Resource
    private WmsCostResultSyncService costResultSyncService;

    @Resource
    private PmOutsourcingOutboundProcessService outsourcingOutboundProcessService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        // 1. 还原登记事务固化的完成上下文与动作 21 成功回执。
        OutsourcingOutboundSagaContext context = JSON.parseObject(
                step.getHandlerPayload(), OutsourcingOutboundSagaContext.class);
        SagaStep costSyncStep = sagaStepService.requireSucceededDependency(step);
        WarehouseOperationReqDto<CostResultSyncReqDto> request = costSyncRequestOf(costSyncStep);
        CostResultSyncRespDto response = JSON.parseObject(
                costSyncStep.getResultPayload(), CostResultSyncRespDto.class);
        // 2. 校验动作 21 回执一致后，只重试 ERP 状态收尾。
        costResultSyncService.verifyResponse(request, response);
        outsourcingOutboundProcessService.finishApproved(context);
        log.info("委外发料状态完成 Saga 步骤已完成，sagaId={}，outboundId={}",
                saga.getId(), context.getOutboundId());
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
