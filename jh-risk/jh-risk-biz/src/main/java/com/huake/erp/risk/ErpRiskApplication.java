package com.huake.erp.risk;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 风控独立微服务启动类
 *
 * @author workbuddy
 * @since 2026-08-06
 */
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.huake.erp.risk.feign")
@EnableScheduling
@SpringBootApplication(scanBasePackages = "com.huake.erp.risk")
public class ErpRiskApplication {

    public static void main(String[] args) {
        SpringApplication.run(ErpRiskApplication.class, args);
    }
}
