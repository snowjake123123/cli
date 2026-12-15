package com.huake.erp.business.service.strategy;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
public class BillingStrategyConfig {

    @Bean
    @Profile("enterprise")
    public BillingStrategy enterpriseBillingStrategy() {
        return new EnterpriseBillingStrategy();
    }

    @Bean
    @Profile("base")
    public BillingStrategy baseBillingStrategy() {
        return new BaseBillingStrategy();
    }
}