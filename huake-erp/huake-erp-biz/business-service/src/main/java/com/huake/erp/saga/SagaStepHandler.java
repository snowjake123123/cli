package com.huake.erp.saga;

import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;

/**
 * Saga 本地步骤处理器。
 *
 * <p>处理器只从当前步骤的 {@code handlerPayload} 和已完成前置步骤的结果读取业务事实，
 * 不重新解释前端请求或当前可变单据数据。步骤状态由 Runner 与业务写入处于同一事务中推进。</p>
 *
 * @author 杨海生
 * @since 2026-08-24
 */
public interface SagaStepHandler {

    /**
     * 返回全局唯一的步骤处理器路由键。
     *
     * @return 路由键
     */
    String handlerKey();

    /**
     * 执行一个 ERP 本地 Saga 步骤。
     *
     * @param saga 所属 Saga 实例
     * @param step 当前步骤，含不可变处理上下文
     */
    void execute(SagaInstance saga, SagaStep step);
}
