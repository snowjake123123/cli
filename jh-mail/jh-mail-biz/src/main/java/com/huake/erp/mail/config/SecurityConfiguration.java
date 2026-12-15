package com.huake.erp.mail.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import javax.annotation.Resource;

/**
 * Web安全配置
 * 配置Token认证过滤器
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@Configuration
@EnableWebSecurity
public class SecurityConfiguration extends WebSecurityConfigurerAdapter {

    @Resource
    private TokenAuthenticationFilter tokenAuthenticationFilter;
    
    @Resource
    private TraceIdFilter traceIdFilter;

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http
            // 禁用CSRF
            .csrf().disable()
            // 无状态session
            .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            .and()
            // 允许所有请求（认证在过滤器中处理）
            .authorizeRequests()
            .anyRequest().permitAll()
            .and()
            // 添加全链路追踪过滤器（最先执行）
            .addFilterBefore(traceIdFilter, UsernamePasswordAuthenticationFilter.class)
            // 添加Token认证过滤器
            .addFilterAfter(tokenAuthenticationFilter, TraceIdFilter.class);
    }
}