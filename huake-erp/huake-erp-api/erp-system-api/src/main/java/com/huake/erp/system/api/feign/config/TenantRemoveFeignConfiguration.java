package com.huake.erp.system.api.feign.config;

import com.alibaba.fastjson2.JSON;
import feign.Request;
import feign.Retryer;
import feign.codec.Decoder;
import feign.codec.Encoder;
import org.springframework.context.annotation.Bean;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * 仅由租户清理 Feign 客户端加载，避免管理端自定义消息转换器影响内部 JSON 协议。
 *
 * @author sunxk
 * @since 2026-11-26
 */
public class TenantRemoveFeignConfiguration {

    /**
     * 保留原调用的 15 秒超时，不跟随重定向携带清理凭证访问其他地址。
     */
    @Bean
    public Request.Options tenantRemoveRequestOptions() {
        return new Request.Options(15000, TimeUnit.MILLISECONDS, 15000, TimeUnit.MILLISECONDS, false);
    }

    /**
     * 超时可能发生在 ERP 已受理之后，禁止 Feign 自动重发删除指令。
     */
    @Bean
    public Retryer tenantRemoveRetryer() {
        return Retryer.NEVER_RETRY;
    }

    /**
     * 指令固定以 UTF-8 JSON 编码，不复用管理端只支持文本的 Gson 转换器。
     */
    @Bean
    public Encoder tenantRemoveEncoder() {
        return (body, type, template) -> {
            template.header("Content-Type", "application/json;charset=UTF-8");
            template.header("Accept", "application/json");
            template.body(JSON.toJSONBytes(body), StandardCharsets.UTF_8);
        };
    }

    /**
     * 直接按 UTF-8 响应字节解码泛型结果，避免中文错误提示被响应头误转码。
     */
    @Bean
    public Decoder tenantRemoveDecoder() {
        return (response, type) -> {
            if (response.body() == null) {
                return null;
            }
            try (InputStream input = response.body().asInputStream()) {
                return JSON.parseObject(input.readAllBytes(), type);
            }
        };
    }
}
