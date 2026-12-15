package com.huake.erp.common.redis.config;

import io.lettuce.core.ClientOptions;
import io.lettuce.core.SocketOptions;
import org.springframework.boot.autoconfigure.data.redis.LettuceClientConfigurationBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Redis 底层连接自愈配置
 * <p>背景：池化的 Redis 连接长期空闲时，极易被网络中间设备/防火墙静默断开（空闲黑洞），
 * 应用复用旧连接直到命令超时才发现，导致周期性"服务卡死需重启"。开启
 * pingBeforeActivateConnection 后，每次从连接池借出连接前先 PING 探测，坏连接即刻被
 * 丢弃并由连接池重建新连接，从根上避免复用坏死连接。SO_KEEPALIVE 作为 OS 层兜底。</p>
 *
 * @author workbuddy
 * @since 2026-08-19
 */
@Configuration
public class RedisSocketKeepAliveConfig {

    /**
     * Lettuce 连接激活前先 PING 校验 + 开启 TCP keepalive，实现坏死连接自愈
     */
    @Bean
    public LettuceClientConfigurationBuilderCustomizer redisSocketKeepAliveCustomizer() {
        return builder -> builder.clientOptions(
                ClientOptions.builder()
                        .pingBeforeActivateConnection(true)
                        .socketOptions(SocketOptions.builder().keepAlive(true).build())
                        .build());
    }
}