package com.huake.erp.message.config;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * @author wangkai
 * @since 2023-08-11
 */
@Data
@Configuration
public class MessageConfig {

    /**
     * redis连接超时时间
     */
    @Value("${spring.redis.timeout}")
    private String redisTimeout;
}
