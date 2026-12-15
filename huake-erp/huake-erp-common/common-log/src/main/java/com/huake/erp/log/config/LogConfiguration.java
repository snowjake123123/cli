package com.huake.erp.log.config;

import com.huake.erp.log.aspect.SysLogAspect;
import lombok.RequiredArgsConstructor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * 日志自动配置
 *
 * @author liuzhouyang
 * @since 2023-01-01
 */
@EnableAsync
@RequiredArgsConstructor
@ConditionalOnWebApplication
@Configuration(proxyBeanMethods = false)
@MapperScan("com.huake.erp.log.support")
public class LogConfiguration {

    /**
     * 日志拦截aop bean
     *
     * @return SysLogAspect
     */
    @Bean
    public SysLogAspect sysLogAspect() {
        return new SysLogAspect();
    }
}
