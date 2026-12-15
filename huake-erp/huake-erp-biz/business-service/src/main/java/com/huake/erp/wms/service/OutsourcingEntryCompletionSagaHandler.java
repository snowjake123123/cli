package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.pm.service.PmAutoOutsourcingEntryService;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.api.dto.InboundAndSupplementReservationRespDto;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmRespDto;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 委外入库确认完成 Saga 步骤处理器。
 *
 * <p>确认入库（动作 3/36）成功后，按固化回执执行 ERP 完成链路：入库成本结转、
 * 实收仓位持久化、系统批次回写、入库单状态 CAS 推进、委外订单回填拆单和
 * 入库通知单生成。本步骤失败只重试 ERP 回写，不会再次发送确认入库。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class OutsourcingEntryCompletionSagaHandler implements SagaStepHandler {

    /**
     * 委外入库完成步骤路由键。
     */
    public static final String HANDLER_KEY = "OUTSOURCING_ENTRY_COMPLETION";

    @Resource
    private SagaStepService sagaStepService;

    @Resource
    private PmAutoOutsourcingEntryService pmAutoOutsourcingEntryService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 按确认入库固化回执完成 ERP 侧全部入库后置业务。
     *
     * @param saga Saga 实例
     * @param step 当前本地步骤，含冻结的入库单上下文
     */
    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        EntrySagaContext context = JSON.parseObject(step.getHandlerPayload(), EntrySagaContext.class);
        SagaStep confirmStep = sagaStepService.requireSucceededDependency(step);
        WmsActionTypeEnum action = WmsActionTypeEnum.of(confirmStep.getActionType());
        Object resultData = parseResult(action, confirmStep.getResultPayload());
        pmAutoOutsourcingEntryService.completeOutsourcingEntryAfterConfirm(context.getEntryId(), action, resultData);
        log.info("委外入库完成 Saga 步骤已完成，sagaId={}，entryId={}，operationId={}",
                saga.getId(), context.getEntryId(), confirmStep.getOperationId());
    }

    /**
     * 按动作类型把固化回执 JSON 还原为 WMS 响应对象。
     */
    private Object parseResult(WmsActionTypeEnum action, String resultPayload) {
        if (WmsActionTypeEnum.INBOUND_AND_SUPPLEMENT_RESERVATION.equals(action)) {
            return JSON.parseObject(resultPayload, InboundAndSupplementReservationRespDto.class);
        }
        return JSON.parseObject(resultPayload, InboundReceiptConfirmRespDto.class);
    }
}
