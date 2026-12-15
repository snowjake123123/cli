package com.huake.erp.saga;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.SagaErrorCode;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Saga 本地步骤处理器注册表。
 *
 * @author 杨海生
 * @since 2026-08-18
 */
@Service
@Slf4j
public class SagaHandlerRegistry {

    private final Map<String, SagaStepHandler> handlerMap;

    public SagaHandlerRegistry(List<SagaStepHandler> handlers) {
        this.handlerMap = handlers.stream()
                .collect(Collectors.toMap(SagaStepHandler::handlerKey, Function.identity()));
    }

    /**
     * 按路由键获取完成处理器
     *
     * @param handlerKey 路由键
     * @return 完成处理器
     */
    public SagaStepHandler get(String handlerKey) {
        SagaStepHandler handler = handlerMap.get(handlerKey);
        if (handler == null) {
            throw new ServiceException(SagaErrorCode.HANDLER_NOT_FOUND);
        }
        return handler;
    }
}
