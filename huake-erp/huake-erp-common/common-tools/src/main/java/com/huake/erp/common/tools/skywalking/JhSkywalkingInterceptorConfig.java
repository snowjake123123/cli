package com.huake.erp.common.tools.skywalking;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class JhSkywalkingInterceptorConfig implements WebMvcConfigurer {
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new TraceIdResponseInterceptor()).addPathPatterns("/**").excludePathPatterns(new String[]{"/"});
    }
}
