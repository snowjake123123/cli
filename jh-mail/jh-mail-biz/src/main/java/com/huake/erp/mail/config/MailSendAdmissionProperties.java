package com.huake.erp.mail.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 邮件发送 Pod 本地容量保护配置。
 *
 * @author Codex
 * @since 2026-07-16
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "mail.send.admission")
public class MailSendAdmissionProperties {

    /** 是否启用 LOW 流量准入限制；关闭后仍保留活跃数和 attempt 观测。 */
    private boolean enabled = true;

    /** 群发单显完整发送链最大并发数。 */
    private int lowMaxConcurrency = 1;

    /** HIGH + LOW 真实 SMTP attempt 在滑动窗口内的软上限。 */
    private int attemptWindowLimit = 60;

    /** attempt 滑动窗口长度，单位秒。 */
    private long attemptWindowSeconds = 60L;

    /** LOW attempt 令牌桶容量。 */
    private int tokenBucketCapacity = 5;

    /** LOW attempt 每秒补充令牌数。 */
    private double tokenRefillPerSecond = 1.0D;

    /** Pod 启动后的线性预热时长，单位秒。 */
    private long warmupSeconds = 60L;

    /** CPU 进入过载的阈值。 */
    private double cpuHighWatermark = 0.70D;

    /** CPU 解除过载的阈值。 */
    private double cpuLowWatermark = 0.55D;

    /** JVM heap 进入过载的阈值。 */
    private double heapHighWatermark = 0.75D;

    /** JVM heap 解除过载的阈值。 */
    private double heapLowWatermark = 0.65D;

    /** 容器内存进入过载的阈值。 */
    private double containerMemoryHighWatermark = 0.80D;

    /** 容器内存解除过载的阈值。 */
    private double containerMemoryLowWatermark = 0.70D;

    /** 从低水位恢复后持续健康多长时间才重新开放 LOW，单位秒。 */
    private long recoveryHealthySeconds = 30L;

    /** 系统负载采样最小间隔，单位毫秒。 */
    private long healthSampleIntervalMillis = 1000L;
}
