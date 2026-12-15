package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.pm.service.PmProductionReturnEntryService;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 生产、委外退料入库冲销收尾 Saga 步骤处理器。
 *
 * <p>冲销入库（动作 4）与门禁提交（动作 19）成功后，结转退料冲销成本、
 * 清除本地操作保护记录并标记远程状态成功。本步骤失败只重试 ERP 回写，
 * 不会再次发送冲销或门禁提交。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class ProductionReturnReverseFinishSagaHandler implements SagaStepHandler {

    /**
     * 退料冲销收尾步骤路由键。
     */
    public static final String HANDLER_KEY = "PRODUCTION_RETURN_REVERSE_FINISH";

    @Resource
    private SagaStepService sagaStepService;

    @Resource
    private PmProductionReturnEntryService pmProductionReturnEntryService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 按冲销与门禁提交固化结果完成 ERP 侧冲销收尾。
     *
     * @param saga Saga 实例
     * @param step 当前本地步骤，含冻结的入库单上下文
     */
    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        EntrySagaContext context = JSON.parseObject(step.getHandlerPayload(), EntrySagaContext.class);
        SagaStep reverseStep = sagaStepService.getForwardStep(saga.getId(), 2);
        if (reverseStep == null) {
            throw new IllegalStateException("退料冲销 Saga 缺少冲销步骤，entryId=" + context.getEntryId());
        }
        pmProductionReturnEntryService.finishReturnReverse(context.getEntryId());
        log.info("退料冲销收尾 Saga 步骤已完成，sagaId={}，entryId={}，operationId={}",
                saga.getId(), context.getEntryId(), reverseStep.getOperationId());
    }
}
