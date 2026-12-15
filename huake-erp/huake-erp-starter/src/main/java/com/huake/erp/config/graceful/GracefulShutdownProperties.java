package com.huake.erp.config.graceful;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.time.Duration;

/**
 * 主服务优雅停机配置
 *
 * @author 杨海生
 * @since 2026-07-21
 */
@Data
@Component
@ConfigurationProperties(prefix = "graceful.shutdown")
public class GracefulShutdownProperties {

    /**
     * 是否启用优雅停机前置协调
     */
    private boolean enabled = true;

    /**
     * Nacos注销最大重试次数
     */
    private int nacosRetryCount = 3;

    /**
     * Nacos注销重试间隔
     */
    private Duration nacosRetryInterval = Duration.ofMillis(200);

    /**
     * RocketMQ消费者排空总超时时间
     */
    private Duration sourceDrainTimeout = Duration.ofSeconds(30);

    /**
     * 校验优雅停机配置
     */
    @PostConstruct
    public void validate() {
        if (nacosRetryCount < 1 || nacosRetryCount > 5) {
            throw new IllegalArgumentException("graceful.shutdown.nacos-retry-count必须在1到5之间");
        }
        if (nacosRetryInterval == null || nacosRetryInterval.isNegative()) {
            throw new IllegalArgumentException("graceful.shutdown.nacos-retry-interval不能为负数");
        }
        if (sourceDrainTimeout == null || sourceDrainTimeout.isZero() || sourceDrainTimeout.isNegative()
                || sourceDrainTimeout.compareTo(Duration.ofSeconds(30)) > 0) {
            throw new IllegalArgumentException("graceful.shutdown.source-drain-timeout必须大于0且不超过30秒");
        }
    }
}
