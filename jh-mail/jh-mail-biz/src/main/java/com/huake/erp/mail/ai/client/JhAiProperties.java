package com.huake.erp.mail.ai.client;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 邮件 AI 调 jh-ai 的配置。润色、翻译、智能建议各对应 jh-ai 的一个场景，用该场景的 API Key 调用
 * （AI 平台「场景」详情里复制；Nacos：jh.ai.keys.&lt;名称&gt;，ACK Secret：JH_AI_KEY_MAIL_POLISH 等）
 *
 * @author ai
 * @since 2026-11-15
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "jh.ai")
public class JhAiProperties {

    /**
     * jh-ai 在 Nacos 里的服务名
     */
    private String serviceName = "jh-ai-biz";

    /**
     * 场景 API Key：名称（mail-polish、mail-translate、mail-suggest）→ sk-jh-...
     */
    private Map<String, String> keys = new HashMap<>();

    /**
     * 连接超时（毫秒）
     */
    private long connectTimeoutMillis = 3000;

    /**
     * 非流式接口读超时（毫秒）
     */
    private long readTimeoutMillis = 10000;

    /**
     * 流式生成最长时间（秒）：要不小于 jh-ai 的总时长上限（1800 秒）。是否超时由 jh-ai 判断
     * （连续 120 秒没有任何数据才算），这里只兜底，不能比 jh-ai 先断
     */
    private long streamTimeoutSeconds = 1860;

    /**
     * 流式生成的空闲超时（秒）：jh-ai 生成期间会定时发保活行，这么久一行都没收到就认为连接已失效，断开并报错
     */
    private long streamIdleSeconds = 150;

    /**
     * 邮件 AI 接口的请求体上限（字节）
     */
    private long maxRequestBytes = 2L * 1024 * 1024;
}
