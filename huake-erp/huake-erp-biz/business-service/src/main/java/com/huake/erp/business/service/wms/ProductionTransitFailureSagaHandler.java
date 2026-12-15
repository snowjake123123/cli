package com.huake.erp.business.service.wms;

import com.huake.erp.saga.SagaFailureHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 生产在途动作 11 明确失败后的业务收尾处理器。
 *
 * <p>在途形成请求被 WMS 明确拒绝时，ERP 未产生任何在途事实，生产任务单保持
 * 已提交状态（后续入库以 WMS 实收为准，无在途可冲减即按普通入库），
 * 无需回退本地单据。收尾仅记录失败原因并确认可终态关闭，释放活动门禁键；
 * 驳回后重新提交生成新事件操作号。</p>
 *
 * @author 杨海生
 * @since 2026-08-26
 */
@Slf4j
@Service
public class ProductionTransitFailureSagaHandler implements SagaFailureHandler {

    /**
     * 生产在途明确失败收尾路由键。
     */
    public static final String HANDLER_KEY = "PRODUCTION_TRANSIT_FAILURE";

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 确认生产在途明确失败的业务收尾。
     *
     * <p>ERP 侧没有需要变更的单据状态，方法幂等：重复调用只追加日志，返回即视为收尾成功，
     * 由 Saga 底座将实例置为终态失败并释放活动门禁键。</p>
     *
     * @param saga Saga 实例
     * @param step 明确失败的动作 11 步骤
     * @param errorCode 稳定错误码
     * @param errorMessage 错误信息
     */
    @Override
    public void handle(SagaInstance saga, SagaStep step, String errorCode, String errorMessage) {
        log.warn("生产在途形成被 WMS 明确拒绝，任务单保持已提交，后续入库按无在途冲减处理，"
                        + "sagaId={}，businessId={}，operationId={}，errorCode={}，errorMessage={}",
                saga.getId(), saga.getBusinessId(), step.getOperationId(), errorCode, errorMessage);
    }
}
