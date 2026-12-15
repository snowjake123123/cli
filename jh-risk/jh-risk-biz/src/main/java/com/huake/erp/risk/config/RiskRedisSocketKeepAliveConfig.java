package com.huake.erp.risk.config;

import io.lettuce.core.ClientOptions;
import io.lettuce.core.SocketOptions;
import org.springframework.boot.autoconfigure.data.redis.LettuceClientConfigurationBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 风控微服务 Redis 底层连接自愈配置
 * <p>与主服务 common-redis 的 RedisSocketKeepAliveConfig 保持一致。
 * 池化的 Redis 连接长期空闲会被网络中间设备静默断开（空闲黑洞），复用旧连接直到命令
 * 超时才发现，导致周期性"服务卡死需重启"。开启 pingBeforeActivateConnection 后，每次
 * 借出连接前先 PING 探测，坏连接即刻被丢弃并重建；SO_KEEPALIVE 作为 OS 层兜底。</p>
 *
 * @author workbuddy
 * @since 2026-08-19
 */
@Configuration
public class RiskRedisSocketKeepAliveConfig {

    /**
     * Lettuce 连接激活前先 PING 校验 + 开启 TCP keepalive，实现坏死连接自愈
     */
    @Bean
    public LettuceClientConfigurationBuilderCustomizer riskRedisSocketKeepAliveCustomizer() {
        return builder -> builder.clientOptions(
                ClientOptions.builder()
                        .pingBeforeActivateConnection(true)
                        .socketOptions(SocketOptions.builder().keepAlive(true).build())
                        .build());
    }
}