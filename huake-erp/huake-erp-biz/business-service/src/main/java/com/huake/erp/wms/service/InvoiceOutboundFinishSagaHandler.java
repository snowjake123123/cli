package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.wms.api.dto.CostResultSyncReqDto;
import com.huake.erp.wms.api.dto.CostResultSyncRespDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.internal.model.InvoiceOutboundSagaContext;
import com.huake.erp.wms.internal.model.InvoiceOutboundQuantityLine;
import com.huake.erp.wms.service.inv.WmsCostResultSyncService;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.enums.SagaStepStatusEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 普通销售出库完成 Saga 步骤处理器。
 *
 * <p>动作 21 成功后只进入 ERP 本地完成事务；失败恢复不会重复调用 WMS、
 * 重复结转成本或重复扣减库存。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class InvoiceOutboundFinishSagaHandler implements SagaStepHandler {

    /**
     * 普通销售出库完成步骤路由键。
     */
    public static final String HANDLER_KEY = "INVOICE_OUTBOUND_FINISH";

    @Resource
    private SagaStepService sagaStepService;

    @Resource
    private WmsCostResultSyncService costResultSyncService;

    @Resource
    private WmsOutboundDeliveryBaseService outboundDeliveryBaseService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 完成普通销售出库单及其 ERP 下游状态。
     *
     * @param saga 所属 Saga 实例
     * @param step 当前本地步骤
     */
    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        log.info("开始执行普通销售出库 ERP 完成 Saga 步骤，sagaId={}，stepId={}",
                saga.getId(), step.getId());
        InvoiceOutboundSagaContext context = JSON.parseObject(
                step.getHandlerPayload(), InvoiceOutboundSagaContext.class);
        // 合并单按出库操作拆分多个动作 21 步骤，完成前须全部核对回执
        List<SagaStep> costSyncSteps = sagaStepService.listBySagaInstanceId(saga.getId()).stream()
                .filter(item -> SagaStepTypeEnum.REMOTE.getValue().equals(item.getStepType()))
                .filter(item -> item.getStepNo() < step.getStepNo())
                .filter(item -> WmsActionTypeEnum.COST_SYNC.getActionType().equals(item.getActionType()))
                .filter(item -> SagaStepStatusEnum.SUCCEEDED.getValue().equals(item.getStepStatus()))
                .sorted(Comparator.comparing(SagaStep::getStepNo))
                .collect(Collectors.toList());
        if (costSyncSteps.isEmpty()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        for (SagaStep costSyncStep : costSyncSteps) {
            WarehouseOperationReqDto<CostResultSyncReqDto> request = costSyncRequestOf(costSyncStep);
            CostResultSyncRespDto response = JSON.parseObject(
                    costSyncStep.getResultPayload(), CostResultSyncRespDto.class);
            costResultSyncService.verifyResponse(request, response);
        }
        List<InvoiceOutboundQuantityLine> quantities = outboundDeliveryBaseService.completeInvoiceOutboundSaga(context);
        if (quantities != null) {
            step.setResultPayload(JSON.toJSONString(quantities));
        } else if (Boolean.TRUE.equals(context.getPerOutboundQuantity()) && step.getResultPayload() == null) {
            throw new IllegalStateException("出库单已完成但缺少数量回写结果，billId=" + context.getOutboundBillId());
        }
        log.info("普通销售出库 ERP 完成 Saga 步骤已完成，sagaId={}，outboundBillId={}，costSyncStepCount={}",
                saga.getId(), context.getOutboundBillId(), costSyncSteps.size());
    }

    /**
     * 从动作 21 固化报文还原请求。
     */
    private WarehouseOperationReqDto<CostResultSyncReqDto> costSyncRequestOf(SagaStep step) {
        if (step == null || step.getRequestPayload() == null || step.getRequestPayload().isBlank()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        WarehouseOperationReqDto<JSONObject> parsed = JSON.parseObject(
                step.getRequestPayload(), WarehouseOperationReqDto.class);
        if (parsed == null || parsed.getOperationId() == null || parsed.getOrgId() == null
                || parsed.getData() == null) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        WarehouseOperationReqDto<CostResultSyncReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId(parsed.getOperationId());
        request.setOrgId(parsed.getOrgId());
        request.setEffectiveAt(parsed.getEffectiveAt());
        request.setData(parsed.getData().toJavaObject(CostResultSyncReqDto.class));
        return request;
    }
}
