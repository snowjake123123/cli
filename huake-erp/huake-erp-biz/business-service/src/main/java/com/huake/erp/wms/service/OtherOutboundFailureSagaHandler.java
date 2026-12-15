package com.huake.erp.wms.service;

import com.huake.erp.saga.SagaFailureHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 其它出库（含盘亏）动作 25 明确失败后的业务收尾处理器。
 *
 * <p>占用分配拣货出库请求被 WMS 明确拒绝时，ERP 未产生任何库存事实，其它出库单
 * 保持原状态（普通其它出库待重新提交，盘亏转单待盘点链路重新触发）。收尾仅记录
 * 失败原因并确认可终态关闭，释放活动门禁键；不会重新生成请求或发送反向库存写
 * 操作。动作 25 成功后的成本与动作 21 失败不适用本处理器，仍走修复闸门。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class OtherOutboundFailureSagaHandler implements SagaFailureHandler {

    /**
     * 其它出库明确失败收尾路由键。
     */
    public static final String HANDLER_KEY = "OTHER_OUTBOUND_FAILURE";

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 确认其它出库明确失败的业务收尾。
     *
     * <p>ERP 侧没有需要变更的单据状态，方法幂等：重复调用只追加日志，返回即视为收尾成功，
     * 由 Saga 底座将实例置为终态失败并释放活动门禁键。</p>
     *
     * @param saga Saga 实例
     * @param step 明确失败的动作 25 步骤
     * @param errorCode 稳定错误码
     * @param errorMessage 错误信息
     */
    @Override
    public void handle(SagaInstance saga, SagaStep step, String errorCode, String errorMessage) {
        log.warn("其它出库占用分配拣货出库被 WMS 明确拒绝，出库单保持原状态等待人工处理，"
                        + "sagaId={}，businessId={}，operationId={}，errorCode={}，errorMessage={}",
                saga.getId(), saga.getBusinessId(), step.getOperationId(), errorCode, errorMessage);
    }
}
