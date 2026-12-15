package com.huake.erp.business.service.wms;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.service.BizSupplyReturnService;
import com.huake.erp.wms.api.dto.ReserveAndBatchAllocateRespDto;
import com.huake.erp.saga.dao.SagaStepMapper;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.SagaStepHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 供应退货提交派发完成处理器：WMS 占用并按批次分配全部生效后，
 * 按登记快照完成单据执行中推进与退货出库单生成。
 *
 * <p>完成动作与派发组终态在同一个 REQUIRES_NEW 事务中提交，
 * 恢复任务重试不会重复推进状态或重复生成出库单。</p>
 *
 * @author 杨海生
 * @since 2026-08-22
 */
@Slf4j
@Service
public class SupplyReturnSubmitDispatchCompletionService implements SagaStepHandler {

    /**
     * 完成处理器路由键。
     */
    public static final String HANDLER_KEY = "SUPPLY_RETURN_SUBMIT";

    @Resource
    private BizSupplyReturnService bizSupplyReturnService;

    @Resource
    private SagaStepMapper dispatchMapper;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        SupplyReturnSubmitDispatchContext context = contextOf(step);
        SagaStep remoteStep = requireRemoteStep(step);
        ReserveAndBatchAllocateRespDto response =
                JSON.parseObject(remoteStep.getResultPayload(), ReserveAndBatchAllocateRespDto.class);
        bizSupplyReturnService.completeSubmit(context, remoteStep.getOperationId(), response);
        log.info("供应退货提交 Saga 步骤已完成，sagaId={}，billId={}", saga.getId(), context.getBillId());
    }

    /**
     * 解析登记事务固化的完成上下文。
     */
    private SupplyReturnSubmitDispatchContext contextOf(SagaStep step) {
        return JSON.parseObject(step.getHandlerPayload(), SupplyReturnSubmitDispatchContext.class);
    }

    /**
     * 提交事件只登记一条 RA 明细，缺失或结果未落均视为数据异常，抛错交由恢复任务重试。
     */
    private SagaStep requireRemoteStep(SagaStep step) {
        SagaStep remoteStep = step.getDependsOnStepId() == null
                ? null : dispatchMapper.selectById(step.getDependsOnStepId());
        if (remoteStep == null || remoteStep.getResultPayload() == null) {
            throw new IllegalStateException("供应退货提交前置远程步骤缺失或结果未落，stepId=" + step.getId());
        }
        return remoteStep;
    }
}
