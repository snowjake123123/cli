package com.huake.erp.wms.service;

import com.huake.erp.saga.SagaFailureHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 调拨出库正向链路远程步骤明确失败后的业务收尾处理器。
 *
 * <p>覆盖出库审核链路的动作 7/9/11：拣配、出库或在途被 WMS 明确拒绝时 ERP 未产生
 * 任何库存事实，出库单保持审核待出库，撤回或修正后可重新审核。收尾记录失败原因
 * 并确认可终态关闭、释放活动门禁键。撤回链路的动作 6/1 失败时不走本处理器：
 * 本地状态已回退而 WMS 占用分配仍在（提交时同步建立），保留修复闸门直至释放成功，
 * 避免占用分配悬空无追踪。</p>
 *
 * @author 杨海生
 * @since 2026-08-26
 */
@Slf4j
@Service
public class TransferOutboundFailureSagaHandler implements SagaFailureHandler {

    /**
     * 调拨出库明确失败收尾路由键。
     */
    public static final String HANDLER_KEY = "TRANSFER_OUTBOUND_FAILURE";

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 确认调拨出库明确失败的业务收尾。
     *
     * <p>ERP 侧没有需要变更的单据状态，方法幂等：重复调用只追加日志，返回即视为收尾成功，
     * 由 Saga 底座将实例置为终态失败并释放活动门禁键。</p>
     *
     * @param saga Saga 实例
     * @param step 明确失败的远程步骤
     * @param errorCode 稳定错误码
     * @param errorMessage 错误信息
     */
    @Override
    public void handle(SagaInstance saga, SagaStep step, String errorCode, String errorMessage) {
        log.warn("调拨出库正向链路被 WMS 明确拒绝，保持审核待出库，"
                        + "sagaId={}，businessId={}，actionType={}，operationId={}，errorCode={}，errorMessage={}",
                saga.getId(), saga.getBusinessId(), step.getActionType(), step.getOperationId(),
                errorCode, errorMessage);
    }
}
