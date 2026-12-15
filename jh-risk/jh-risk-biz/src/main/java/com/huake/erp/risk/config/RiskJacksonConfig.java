package com.huake.erp.risk.config;

import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 风控微服务 Jackson 配置
 * <p>将 Long 序列化为字符串，避免雪花 ID（超过 JS Number.MAX_SAFE_INTEGER）在前端往返时精丢失，
 * 从而升级 unlock/module/whitelist/override 等携带主键回传的交互。与主服务保持一致。</p>
 *
 * @author workbuddy
 * @since 2026-08-14
 */
@Configuration
public class RiskJacksonConfig {

    /**
     * Long/long 统一以字符串形式输出，前端按字符串透传即可无损回传
     */
    @Bean
    public Jackson2ObjectMapperBuilderCustomizer riskLongToStringCustomizer() {
        return builder -> {
            builder.serializerByType(Long.class, ToStringSerializer.instance);
            builder.serializerByType(Long.TYPE, ToStringSerializer.instance);
        };
    }
}