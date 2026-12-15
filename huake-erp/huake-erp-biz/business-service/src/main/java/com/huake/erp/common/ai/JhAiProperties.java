package com.huake.erp.common.ai;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 主服务调 jh-ai 的配置。每个 AI 功能对应 jh-ai 的一个场景，用该场景的 API Key 调用
 * （AI 平台「场景」详情里复制；Nacos：jh.ai.keys.&lt;名称&gt;，ACK Secret：JH_AI_KEY_&lt;名称&gt;）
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
     * 场景 API Key：名称 → sk-jh-...（名称如 flashnote-summary、marketing-card-ocr）
     */
    private Map<String, String> keys = new HashMap<>();

    /**
     * 连接超时（毫秒）
     */
    private long connectTimeoutMillis = 3000;

    /**
     * 查询类接口读超时（毫秒）
     */
    private long readTimeoutMillis = 10000;

    /**
     * 同步调用读超时（毫秒）：转写一段约 60 秒的录音、生成纪要都在这个时间内返回
     */
    private long invokeTimeoutMillis = 120000;
}
