package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.pm.service.PmProductionReturnEntryService;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmRespDto;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 生产、委外退料入库确认完成 Saga 步骤处理器。
 *
 * <p>确认入库（动作 3）成功后，按固化回执执行 ERP 完成链路：回执一致性校验、
 * 退料成本结转、产品成本回写、来源物料累计退料量回填、入库单状态 CAS 推进和
 * 远程状态标记。本步骤失败只重试 ERP 回写，不会再次发送确认入库。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class ProductionReturnEntryCompletionSagaHandler implements SagaStepHandler {

    /**
     * 退料入库完成步骤路由键。
     */
    public static final String HANDLER_KEY = "PRODUCTION_RETURN_ENTRY_COMPLETION";

    @Resource
    private SagaStepService sagaStepService;

    @Resource
    private PmProductionReturnEntryService pmProductionReturnEntryService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 按确认入库固化回执完成 ERP 侧全部退料入库后置业务。
     *
     * @param saga Saga 实例
     * @param step 当前本地步骤，含冻结的入库单上下文
     */
    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        EntrySagaContext context = JSON.parseObject(step.getHandlerPayload(), EntrySagaContext.class);
        SagaStep confirmStep = sagaStepService.requireSucceededDependency(step);
        WmsActionTypeEnum action = WmsActionTypeEnum.of(confirmStep.getActionType());
        if (!WmsActionTypeEnum.INBOUND.equals(action)) {
            // 换用流程定义错误码后补充告警日志，保留 saga 与入库单定位信息
            log.warn("退料入库完成 Saga 依赖步骤动作类型非入库，sagaId={}，entryId={}，actionType={}",
                    saga.getId(), context.getEntryId(), confirmStep.getActionType());
            throw new ServiceException(WmsErrorCode.WMS_SAGA_DEFINITION_INVALID);
        }
        InboundReceiptConfirmRespDto response =
                JSON.parseObject(confirmStep.getResultPayload(), InboundReceiptConfirmRespDto.class);
        pmProductionReturnEntryService.completeReturnEntryAfterConfirm(context.getEntryId(), response);
        log.info("退料入库完成 Saga 步骤已完成，sagaId={}，entryId={}，operationId={}",
                saga.getId(), context.getEntryId(), confirmStep.getOperationId());
    }
}
