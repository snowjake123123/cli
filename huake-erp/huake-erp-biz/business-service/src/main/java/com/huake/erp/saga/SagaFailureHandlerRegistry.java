package com.huake.erp.saga;

import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Saga 业务失败收尾处理器注册表。
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Service
@Slf4j
public class SagaFailureHandlerRegistry {

    private final Map<String, SagaFailureHandler> handlerMap;

    /**
     * 创建失败处理器注册表。
     *
     * @param handlers 应用内失败处理器
     */
    public SagaFailureHandlerRegistry(List<SagaFailureHandler> handlers) {
        this.handlerMap = handlers.stream()
                .collect(Collectors.toMap(SagaFailureHandler::handlerKey, Function.identity()));
    }

    /**
     * 按路由键查找处理器。
     *
     * @param handlerKey 路由键
     * @return 处理器；未配置时返回 null
     */
    public SagaFailureHandler find(String handlerKey) {
        return handlerKey == null ? null : handlerMap.get(handlerKey);
    }
}
