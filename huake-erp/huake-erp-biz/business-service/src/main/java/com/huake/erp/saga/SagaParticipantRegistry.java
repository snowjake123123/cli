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
 * Saga 参与服务适配器注册表。
 *
 * <p>新增微服务只需注册自己的适配器，不修改通用执行器的路由分支。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Service
@Slf4j
public class SagaParticipantRegistry {

    private final Map<String, SagaParticipantAdapter> adapterMap;

    /**
     * 创建参与服务注册表。
     *
     * @param adapters 应用内全部参与服务适配器
     */
    public SagaParticipantRegistry(List<SagaParticipantAdapter> adapters) {
        this.adapterMap = adapters.stream()
                .collect(Collectors.toMap(adapter -> adapter.targetService().toUpperCase(), Function.identity()));
    }

    /**
     * 按目标服务获取适配器。
     *
     * @param targetService 目标服务
     * @return 参与服务适配器
     */
    public SagaParticipantAdapter get(String targetService) {
        SagaParticipantAdapter adapter = targetService == null ? null
                : adapterMap.get(targetService.toUpperCase());
        if (adapter == null) {
            throw new ServiceException(SagaErrorCode.ACTION_UNSUPPORTED);
        }
        return adapter;
    }

    /**
     * 按目标服务和步骤路由获取参与者。
     *
     * @param targetService 目标服务
     * @param routeKey 执行、查询或补偿路由
     * @return 参与服务适配器
     */
    public SagaParticipantAdapter get(String targetService, String routeKey) {
        SagaParticipantAdapter adapter = get(targetService);
        if (!adapter.supportsRoute(routeKey)) {
            throw new ServiceException(SagaErrorCode.ACTION_UNSUPPORTED);
        }
        return adapter;
    }
}
