package com.huake.erp;

import com.huake.erp.common.feign.annotation.EnableErpFeignClients;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;


/**
 * 启动类
 *
 * @author xiaokang
 * @since 2022-12-08
 */
@EnableErpFeignClients
@EnableDiscoveryClient
@SpringBootApplication
@EnableCaching
@EnableWebSecurity
@EnableAspectJAutoProxy
@EnableGlobalMethodSecurity(prePostEnabled = true, securedEnabled = true, jsr250Enabled = true)
public class ErpMainApplication {

    /**
     * 启动ERP主服务
     *
     * @param args 启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(ErpMainApplication.class, args);
    }
}
