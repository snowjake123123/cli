package com.huake.erp.wms.service;

import com.huake.erp.saga.SagaFailureHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 调拨入库动作 3 明确失败后的业务收尾处理器。
 *
 * <p>确认实收请求被 WMS 明确拒绝时，ERP 未产生任何库存事实，调拨入库单保持
 * 已提交待完成状态（完成 CAS 未推进），无需回退本地单据。收尾仅记录失败原因
 * 并确认可终态关闭，释放活动门禁键；取消提交修正收货草稿后可重新提交。</p>
 *
 * @author 杨海生
 * @since 2026-08-26
 */
@Slf4j
@Service
public class TransferInboundFailureSagaHandler implements SagaFailureHandler {

    /**
     * 调拨入库明确失败收尾路由键。
     */
    public static final String HANDLER_KEY = "TRANSFER_INBOUND_FAILURE";

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 确认调拨入库明确失败的业务收尾。
     *
     * <p>ERP 侧没有需要变更的单据状态，方法幂等：重复调用只追加日志，返回即视为收尾成功，
     * 由 Saga 底座将实例置为终态失败并释放活动门禁键。</p>
     *
     * @param saga Saga 实例
     * @param step 明确失败的动作 3 步骤
     * @param errorCode 稳定错误码
     * @param errorMessage 错误信息
     */
    @Override
    public void handle(SagaInstance saga, SagaStep step, String errorCode, String errorMessage) {
        log.warn("调拨入库确认实收被 WMS 明确拒绝，入库单保持已提交待完成，取消提交修正后可重新提交，"
                        + "sagaId={}，businessId={}，operationId={}，errorCode={}，errorMessage={}",
                saga.getId(), saga.getBusinessId(), step.getOperationId(), errorCode, errorMessage);
    }
}
