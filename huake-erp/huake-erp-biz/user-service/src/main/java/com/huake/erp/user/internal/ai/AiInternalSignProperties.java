package com.huake.erp.user.internal.ai;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * jh-ai 调用主服务内部接口（/internal/ai/**）的签名配置
 *
 * @author ai
 * @since 2026-11-15
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "ai.internal")
public class AiInternalSignProperties {

    /**
     * 与 jh-ai 共享的签名密钥（Nacos ai.internal.secret / configmap AI_INTERNAL_SECRET）；为空时一律拒绝
     */
    private String secret;

    /**
     * 允许的调用方编码（请求头 X-AI-App）
     */
    private String allowedApp = "jh-ai";

    /**
     * 允许的时间差（秒），nonce 覆盖双向时间窗并多保留 60 秒
     */
    private long maxSkewSeconds = 300;
}
