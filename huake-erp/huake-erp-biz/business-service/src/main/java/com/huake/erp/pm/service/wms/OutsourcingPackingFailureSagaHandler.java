package com.huake.erp.pm.service.wms;

import com.huake.erp.saga.SagaFailureHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 委外拣配动作 7 明确失败后的业务收尾处理器。
 *
 * <p>整单拣货请求被 WMS 明确拒绝时，ERP 未产生任何拣货事实，拣配单保持
 * 待确认状态（完成 CAS 未推进），无需回退本地单据。收尾仅记录失败原因
 * 并确认可终态关闭，释放活动门禁键；人工修正拣配内容后可重新确认。</p>
 *
 * @author 杨海生
 * @since 2026-08-26
 */
@Slf4j
@Service
public class OutsourcingPackingFailureSagaHandler implements SagaFailureHandler {

    /**
     * 委外拣配明确失败收尾路由键。
     */
    public static final String HANDLER_KEY = "OUTSOURCING_PACKING_FAILURE";

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 确认委外拣配明确失败的业务收尾。
     *
     * <p>ERP 侧没有需要变更的单据状态，方法幂等：重复调用只追加日志，返回即视为收尾成功，
     * 由 Saga 底座将实例置为终态失败并释放活动门禁键。</p>
     *
     * @param saga Saga 实例
     * @param step 明确失败的动作 7 步骤
     * @param errorCode 稳定错误码
     * @param errorMessage 错误信息
     */
    @Override
    public void handle(SagaInstance saga, SagaStep step, String errorCode, String errorMessage) {
        log.warn("委外拣配整单拣货被 WMS 明确拒绝，拣配单保持待确认，人工修正后可重新确认，"
                        + "sagaId={}，businessId={}，operationId={}，errorCode={}，errorMessage={}",
                saga.getId(), saga.getBusinessId(), step.getOperationId(), errorCode, errorMessage);
    }
}
