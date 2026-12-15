package com.huake.erp.mail.config.graceful;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.time.Duration;

/**
 * 优雅停机配置属性
 *
 * @author 杨海生
 * @since 2025-01-15
 */
@Data
@Component
@ConfigurationProperties(prefix = "graceful.shutdown")
public class GracefulShutdownProperties {

    /**
     * 是否启用优雅停机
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
     * 消息消费者和邮件监听器排空总超时时间
     */
    private Duration sourceDrainTimeout = Duration.ofSeconds(30);

    /**
     * 邮件监听器停止超时时间
     */
    private Duration listenerStopTimeout = Duration.ofSeconds(5);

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
        if (listenerStopTimeout == null || listenerStopTimeout.isZero() || listenerStopTimeout.isNegative()
                || listenerStopTimeout.compareTo(sourceDrainTimeout) > 0) {
            throw new IllegalArgumentException("graceful.shutdown.listener-stop-timeout必须大于0且不超过来源排空时间");
        }
    }
}
