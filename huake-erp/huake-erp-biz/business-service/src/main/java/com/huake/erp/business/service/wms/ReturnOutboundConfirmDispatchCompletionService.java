package com.huake.erp.business.service.wms;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.api.dto.CostResultSyncReqDto;
import com.huake.erp.wms.api.dto.CostResultSyncRespDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmRespDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.service.WmsReturnOutboundDeliveryService;
import com.huake.erp.wms.service.inv.WmsCostResultSyncService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 供应退货出库审核派发完成处理器（四步链路的第 4 步）。
 *
 * <p>新四步链路依赖动作 21：校验成本同步成功回执后只做出库单 CAS 推进与
 * 供应退货单完成回写；存量两步链路依赖动作 14，保留原内联成本结转与
 * 动作 21 直调语义。完成动作与派发组终态在同一个事务中提交，
 * 恢复任务重试不会重复扣库存、重复结转或重复回写。</p>
 *
 * @author 杨海生
 * @since 2026-08-22
 */
@Slf4j
@Service
public class ReturnOutboundConfirmDispatchCompletionService implements SagaStepHandler {

    /**
     * 完成处理器路由键。
     */
    public static final String HANDLER_KEY = "RETURN_OUTBOUND_CONFIRM";

    @Resource
    private WmsReturnOutboundDeliveryService returnOutboundDeliveryService;

    @Resource
    private SagaStepService sagaStepService;

    @Resource
    private WmsCostResultSyncService costResultSyncService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        ReturnOutboundConfirmDispatchContext context = contextOf(step);
        SagaStep dependency = sagaStepService.requireSucceededDependency(step);
        if (WmsActionTypeEnum.COST_SYNC.getActionType().equals(dependency.getActionType())) {
            // 1. 新四步链路：动作 21 已成功，校验回执后只做 ERP 状态收尾。
            verifyCostSyncResponse(dependency);
            returnOutboundDeliveryService.finishSupplyReturnOutbound(context);
        } else {
            // 2. 存量两步链路：依赖动作 14，保留原内联成本结转与动作 21 直调语义。
            PickAndOutboundConfirmRespDto response = JSON.parseObject(
                    dependency.getResultPayload(), PickAndOutboundConfirmRespDto.class);
            returnOutboundDeliveryService.completeSupplyReturnOutbound(context, dependency.getOperationId(), response);
        }
        log.info("供应退货出库审核 Saga 步骤已完成，sagaId={}，outboundBillId={}",
                saga.getId(), context.getOutboundBillId());
    }

    /**
     * 解析登记事务固化的完成上下文。
     */
    private ReturnOutboundConfirmDispatchContext contextOf(SagaStep step) {
        if (step.getHandlerPayload() == null) {
            throw new IllegalStateException("供应退货出库 Saga 步骤上下文缺失，stepId=" + step.getId());
        }
        return JSON.parseObject(step.getHandlerPayload(), ReturnOutboundConfirmDispatchContext.class);
    }

    /**
     * 从固化报文还原动作 21 请求并校验成功回执一致性。
     */
    private void verifyCostSyncResponse(SagaStep costSyncStep) {
        if (costSyncStep.getRequestPayload() == null || costSyncStep.getResultPayload() == null) {
            throw new IllegalStateException("供应退货出库动作 21 报文或回执缺失，stepId=" + costSyncStep.getId());
        }
        WarehouseOperationReqDto<JSONObject> parsed = JSON.parseObject(
                costSyncStep.getRequestPayload(), WarehouseOperationReqDto.class);
        WarehouseOperationReqDto<CostResultSyncReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId(parsed.getOperationId());
        request.setOrgId(parsed.getOrgId());
        request.setEffectiveAt(parsed.getEffectiveAt());
        request.setData(parsed.getData().toJavaObject(CostResultSyncReqDto.class));
        CostResultSyncRespDto response = JSON.parseObject(
                costSyncStep.getResultPayload(), CostResultSyncRespDto.class);
        costResultSyncService.verifyResponse(request, response);
    }
}
