package com.huake.erp.wms.service;

import com.huake.erp.saga.SagaFailureHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 入库类单据确认链路远程步骤明确失败后的业务收尾处理器。
 *
 * <p>仅覆盖采购/生产/委外/销售退货/退料/其它入库确认链路的动作 3/36：
 * 确认入库被 WMS 明确拒绝时，ERP 未产生任何库存事实，入库单保持执行中
 * （完成 CAS 未推进），撤回审核修正数据后可重新审核。收尾记录失败原因并确认
 * 可终态关闭、释放活动门禁键，避免单据编辑、撤回被修复闸门长期锁死。
 * 冲销链路的动作 4 与门禁提交动作 19 失败时不走本处理器：本地已回退而 WMS
 * 库存事实或操作保护仍在，保留修复闸门直至门禁提交成功或人工修复。</p>
 *
 * @author 杨海生
 * @since 2026-08-26
 */
@Slf4j
@Service
public class EntryInboundFailureSagaHandler implements SagaFailureHandler {

    /**
     * 入库类单据明确失败收尾路由键。
     */
    public static final String HANDLER_KEY = "ENTRY_INBOUND_FAILURE";

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 确认入库类单据明确失败的业务收尾。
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
        log.warn("入库类单据确认链路被 WMS 明确拒绝，保持执行中可撤回重审，"
                        + "sagaId={}，businessId={}，actionType={}，operationId={}，errorCode={}，errorMessage={}",
                saga.getId(), saga.getBusinessId(), step.getActionType(), step.getOperationId(),
                errorCode, errorMessage);
    }
}
