package com.huake.erp.business.service.wms;

import com.huake.erp.saga.SagaFailureHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 供应退货出库动作 14 明确失败后的业务收尾处理器。
 *
 * <p>拣货并出库请求被 WMS 明确拒绝时，ERP 未产生任何库存事实，出库单保持
 * 待出库状态，无需回退本地单据；提交时动作 34 建立的占用分配仍在 WMS，
 * 重新发起出库按原单据复用。收尾仅记录失败原因并确认可终态关闭，释放活动
 * 门禁键后可由人工重新发起出库；不会重新生成请求或发送反向库存写操作。
 * 动作 14 成功后的成本与动作 21 失败不适用本处理器，仍走修复闸门保留待核算状态。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class ReturnOutboundFailureSagaHandler implements SagaFailureHandler {

    /**
     * 供应退货出库明确失败收尾路由键。
     */
    public static final String HANDLER_KEY = "RETURN_OUTBOUND_FAILURE";

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 确认供应退货出库明确失败的业务收尾。
     *
     * <p>ERP 侧没有需要变更的单据状态，方法幂等：重复调用只追加日志，返回即视为收尾成功，
     * 由 Saga 底座将实例置为终态失败并释放活动门禁键。</p>
     *
     * @param saga Saga 实例
     * @param step 明确失败的动作 14 步骤
     * @param errorCode 稳定错误码
     * @param errorMessage 错误信息
     */
    @Override
    public void handle(SagaInstance saga, SagaStep step, String errorCode, String errorMessage) {
        log.warn("供应退货出库拣货并出库被 WMS 明确拒绝，出库单保持待出库，等待人工重新发起，"
                        + "sagaId={}，businessId={}，operationId={}，errorCode={}，errorMessage={}",
                saga.getId(), saga.getBusinessId(), step.getOperationId(), errorCode, errorMessage);
    }
}
