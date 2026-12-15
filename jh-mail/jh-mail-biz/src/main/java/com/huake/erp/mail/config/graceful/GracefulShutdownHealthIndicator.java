package com.huake.erp.mail.config.graceful;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 优雅停机健康检查指标
 *
 * @author 杨海生
 * @since 2025-01-15
 */
@Component
public class GracefulShutdownHealthIndicator implements HealthIndicator {

    @Resource
    private UndertowGracefulShutdownConfig shutdownConfig;

    @Resource
    private GracefulShutdownProperties properties;

    @Override
    public Health health() {
        if (!properties.isEnabled()) {
            return Health.up()
                    .withDetail("graceful-shutdown", "disabled")
                    .build();
        }

        boolean isShuttingDown = shutdownConfig.isShuttingDown();
        int activeRequests = shutdownConfig.getActiveRequests();

        Health.Builder builder = isShuttingDown ? Health.outOfService() : Health.up();

        return builder
                .withDetail("graceful-shutdown", "enabled")
                .withDetail("shutting-down", isShuttingDown)
                .withDetail("active-requests", activeRequests)
                .withDetail("source-drain-timeout", properties.getSourceDrainTimeout())
                .withDetail("listener-stop-timeout", properties.getListenerStopTimeout())
                .build();
    }
}
