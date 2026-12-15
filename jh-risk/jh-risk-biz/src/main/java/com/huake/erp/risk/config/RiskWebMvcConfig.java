package com.huake.erp.risk.config;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.annotation.Resource;

/**
 * 风控 WebMvc 配置：注册管理接口鉴权拦截器
 * <p>仅拦截 /system/risk/** 管理接口；/risk/check、/risk/preview（网关内部调用，无 /system 前缀）不拦截</p>
 *
 * @author workbuddy
 * @since 2026-08-10
 */
@Configuration
public class RiskWebMvcConfig implements WebMvcConfigurer {

    @Resource
    private RiskAdminAuthInterceptor riskAdminAuthInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 注意：ApiUrlConstant.SYSTEM="system/" 无前导斜杠，AntPathMatcher 匹配不到 /system/risk/**，需显式加 "/"
        registry.addInterceptor(riskAdminAuthInterceptor)
                .addPathPatterns("/" + ApiUrlConstant.SYSTEM + "risk/**")
                // 组织初始化接口为网关/主服务/管理台新增租户、组织时的内部幂等调用（无登录态），精确豁免鉴权
                .excludePathPatterns("/system/risk/org/init");
    }
}