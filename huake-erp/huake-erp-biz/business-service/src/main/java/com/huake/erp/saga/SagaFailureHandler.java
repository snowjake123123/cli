package com.huake.erp.saga;

import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;

/**
 * Saga 明确失败后的业务收尾处理器。
 *
 * <p>处理器只允许在参与服务确认无业务效果后执行 ERP 本地状态收尾，例如置为失败、恢复审批
 * 状态和记录可重提条件；不得重新生成请求或直接发送反向库存写操作。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
public interface SagaFailureHandler {

    /**
     * 返回处理器路由键。
     *
     * @return 路由键
     */
    String handlerKey();

    /**
     * 在独立本地事务中完成业务失败收尾。
     *
     * @param saga Saga 实例
     * @param step 明确失败步骤
     * @param errorCode 稳定错误码
     * @param errorMessage 错误信息
     */
    void handle(SagaInstance saga, SagaStep step, String errorCode, String errorMessage);
}
