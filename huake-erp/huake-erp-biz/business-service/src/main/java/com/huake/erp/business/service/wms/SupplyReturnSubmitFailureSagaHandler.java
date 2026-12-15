package com.huake.erp.business.service.wms;

import com.huake.erp.saga.SagaFailureHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 供应退货提交动作 34 明确失败后的业务收尾处理器。
 *
 * <p>占用并按指定批次分配请求被 WMS 明确拒绝时（可用量不足、批次事实变化等），
 * ERP 未产生任何库存事实，供应退货单保持提交前状态，完成 CAS 未推进。
 * 收尾仅记录失败原因并确认可终态关闭，释放活动门禁键；人工调整草稿后可
 * 取消提交重新走提交校验，不会重新生成请求或发送反向库存写操作。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class SupplyReturnSubmitFailureSagaHandler implements SagaFailureHandler {

    /**
     * 供应退货提交明确失败收尾路由键。
     */
    public static final String HANDLER_KEY = "SUPPLY_RETURN_SUBMIT_FAILURE";

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 确认供应退货提交明确失败的业务收尾。
     *
     * <p>ERP 侧没有需要变更的单据状态，方法幂等：重复调用只追加日志，返回即视为收尾成功，
     * 由 Saga 底座将实例置为终态失败并释放活动门禁键。</p>
     *
     * @param saga Saga 实例
     * @param step 明确失败的动作 34 步骤
     * @param errorCode 稳定错误码
     * @param errorMessage 错误信息
     */
    @Override
    public void handle(SagaInstance saga, SagaStep step, String errorCode, String errorMessage) {
        log.warn("供应退货提交占用并按批次分配被 WMS 明确拒绝，单据保持提交前状态，等待人工调整后重新提交，"
                        + "sagaId={}，businessId={}，operationId={}，errorCode={}，errorMessage={}",
                saga.getId(), saga.getBusinessId(), step.getOperationId(), errorCode, errorMessage);
    }
}
