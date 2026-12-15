package com.huake.erp.business.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.annotation.Resource;

/**
 * 本位币切换冻结拦截器注册（GGXM-2285）。
 *
 * <p>独立于 common-config 的 WebMvcConfig 注册，冻结拦截仅在本服务生效；路径粒度的
 * 放行由拦截器内部（写方法 + 放行前缀）控制。</p>
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Slf4j
@Configuration
public class BaseCurrencyFreezeWebConfig implements WebMvcConfigurer {

    @Resource
    private BaseCurrencyFreezeInterceptor baseCurrencyFreezeInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(baseCurrencyFreezeInterceptor).addPathPatterns("/**");
    }
}
