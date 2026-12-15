package com.huake.erp.mail.config.graceful;

import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

/**
 * 优雅停机监控端点
 *
 * @author 杨海生
 * @since 2025-01-15
 */
@Component
@Endpoint(id = "graceful-shutdown")
public class GracefulShutdownEndpoint {

    @Resource
    private UndertowGracefulShutdownConfig shutdownConfig;

    @Resource
    private GracefulShutdownProperties properties;

    @ReadOperation
    public Map<String, Object> gracefulShutdown() {
        Map<String, Object> info = new HashMap<>();

        // 基础配置信息
        info.put("enabled", properties.isEnabled());
        info.put("nacosRetryCount", properties.getNacosRetryCount());
        info.put("nacosRetryInterval", properties.getNacosRetryInterval());
        info.put("sourceDrainTimeout", properties.getSourceDrainTimeout());
        info.put("listenerStopTimeout", properties.getListenerStopTimeout());

        // 运行时状态
        info.put("shuttingDown", shutdownConfig.isShuttingDown());
        info.put("activeRequests", shutdownConfig.getActiveRequests());

        // 系统信息
        Runtime runtime = Runtime.getRuntime();
        info.put("totalMemory", runtime.totalMemory());
        info.put("freeMemory", runtime.freeMemory());
        info.put("maxMemory", runtime.maxMemory());
        info.put("availableProcessors", runtime.availableProcessors());

        return info;
    }
}
