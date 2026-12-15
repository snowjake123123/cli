package com.huake.erp.risk.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * jh-risk 为内部判定服务，不做 Spring Security 级别的认证：
 * 调用方（网关）已通过 X-Token / Authorization 透传用户凭证，
 * 真正的用户解析与鉴权在 {@code RiskCheckController} 内基于 token 完成。
 * 因此此处放行全部请求，避免默认安全链拦截网关的 /risk/check 调用。
 */
@Configuration
@EnableWebSecurity
public class RiskSecurityConfig {

    @Bean
    public SecurityFilterChain riskFilterChain(HttpSecurity http) throws Exception {
        http.csrf().disable()
                .authorizeHttpRequests()
                .anyRequest().permitAll();
        return http.build();
    }
}
