package com.huake.erp.user.internal.ai;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;

/**
 * 注册 /internal/ai/* 验签过滤器（nonce 记 Redis）
 *
 * @author ai
 * @since 2026-11-15
 */
@Configuration
public class AiInternalSignFilterConfig {

    /**
     * 验签过滤器，排在最前面
     *
     * @param properties          签名配置
     * @param stringRedisTemplate Redis
     * @return 过滤器注册
     */
    @Bean
    public FilterRegistrationBean<AiInternalSignFilter> aiInternalSignFilter(AiInternalSignProperties properties,
                                                                           StringRedisTemplate stringRedisTemplate) {
        AiInternalSignFilter filter = new AiInternalSignFilter(properties, (key, ttl) -> Boolean.TRUE.equals(
                stringRedisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofSeconds(ttl))));
        FilterRegistrationBean<AiInternalSignFilter> bean = new FilterRegistrationBean<>(filter);
        bean.addUrlPatterns("/internal/ai/*");
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE);
        bean.setName("aiInternalSignFilter");
        return bean;
    }
}
