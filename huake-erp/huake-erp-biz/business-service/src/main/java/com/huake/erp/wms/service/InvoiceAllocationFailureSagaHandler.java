package com.huake.erp.wms.service;

import com.huake.erp.saga.SagaFailureHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 销售普通拣配库存分配明确失败后的业务收尾处理器。
 *
 * <p>分配请求被 WMS 明确拒绝时，ERP 未产生任何分配事实，拣配包装单保持待分配状态，
 * 无需回退本地单据。收尾仅记录失败原因并确认可终态关闭，释放活动门禁键后用户可通过
 * 换配等人工入口重新分配；不会重新生成请求或发送反向库存写操作。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class InvoiceAllocationFailureSagaHandler implements SagaFailureHandler {

    /**
     * 销售普通拣配库存分配失败收尾路由键。
     */
    public static final String HANDLER_KEY = "INVOICE_ALLOCATION_FAILURE";

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 确认分配明确失败的业务收尾。
     *
     * <p>ERP 侧没有需要变更的单据状态，方法幂等：重复调用只追加日志，返回即视为收尾成功，
     * 由 Saga 底座将实例置为终态失败并释放活动门禁键。</p>
     *
     * @param saga Saga 实例
     * @param step 明确失败的分配步骤
     * @param errorCode 稳定错误码
     * @param errorMessage 错误信息
     */
    @Override
    public void handle(SagaInstance saga, SagaStep step, String errorCode, String errorMessage) {
        log.warn("销售普通拣配库存分配被 WMS 明确拒绝，拣配单保持待分配，等待人工重新分配，"
                        + "sagaId={}，businessId={}，operationId={}，errorCode={}，errorMessage={}",
                saga.getId(), saga.getBusinessId(), step.getOperationId(), errorCode, errorMessage);
    }
}
