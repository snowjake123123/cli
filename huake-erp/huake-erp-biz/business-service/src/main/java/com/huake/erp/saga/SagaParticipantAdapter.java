package com.huake.erp.saga;

import com.huake.erp.saga.entity.SagaStep;

/**
 * Saga 参与服务适配器契约。
 *
 * <p>协调器只依赖该契约，不依赖具体微服务的 DTO、Feign 或动作枚举。参与服务必须使用步骤中
 * 固化的 operationId 和请求报文完成幂等执行，并在人工修复状态下先查询原请求。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
public interface SagaParticipantAdapter {

    /**
     * 返回参与服务路由名。
     *
     * @return 参与服务名
     */
    String targetService();

    /**
     * 判断参与服务是否提供指定路由。
     *
     * @param routeKey 步骤路由键
     * @return 是否支持
     */
    default boolean supportsRoute(String routeKey) {
        return routeKey != null && !routeKey.isBlank();
    }

    /**
     * 执行一个已固化的正向远程步骤。
     *
     * @param step Saga 步骤
     * @return 统一远程结果
     */
    RemoteStepResult execute(SagaStep step);

    /**
     * 只查询原 operationId 的执行事实，不发送写请求。
     *
     * @param step 已固化的远程步骤
     * @return 查询结果
     */
    RemoteStepResult query(SagaStep step);

    /**
     * 执行显式补偿步骤。
     *
     * @param step 已固化的补偿步骤
     * @return 补偿结果
     */
    RemoteStepResult compensate(SagaStep step);
}
