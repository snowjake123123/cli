package com.huake.erp.business.service.wms.common;

import com.huake.erp.saga.SagaFailureHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 辅料占用远程步骤明确失败后的业务收尾处理器。
 *
 * <p>仅覆盖占用侧动作 24：占用并分配被 WMS 明确拒绝（可用量不足等）时，
 * ERP 未产生任何库存事实，订单保持审核状态（辅料无 ERP 完成回写），
 * 驳回或取消审核后修正数据可重新提交，收尾记录失败原因并确认可终态关闭、
 * 释放活动门禁键。释放侧动作 6/1 失败时不走本处理器：本地已回退而 WMS 占用
 * 仍在，保留修复闸门直至释放成功，避免占用分配悬空无追踪。</p>
 *
 * @author 杨海生
 * @since 2026-08-26
 */
@Slf4j
@Service
public class MaterialReservationFailureSagaHandler implements SagaFailureHandler {

    /**
     * 辅料占用明确失败收尾路由键。
     */
    public static final String HANDLER_KEY = "MATERIAL_RESERVATION_FAILURE";

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 确认辅料占用明确失败的业务收尾。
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
        log.warn("辅料占用步骤被 WMS 明确拒绝，保持审核状态可驳回重提，"
                        + "sagaId={}，businessId={}，actionType={}，operationId={}，errorCode={}，errorMessage={}",
                saga.getId(), saga.getBusinessId(), step.getActionType(), step.getOperationId(),
                errorCode, errorMessage);
    }
}
