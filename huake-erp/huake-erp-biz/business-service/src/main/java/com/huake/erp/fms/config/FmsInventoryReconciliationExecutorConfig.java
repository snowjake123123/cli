package com.huake.erp.fms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * 库存对账异步构建专用有界执行器配置。
 *
 * @author kimi0614
 * @since 2026-08-20
 */
@Configuration
@EnableScheduling
public class FmsInventoryReconciliationExecutorConfig {

    /**
     * 创建库存对账构建执行器。
     *
     * @return 有界线程池
     */
    @Bean("inventoryReconciliationTaskExecutor")
    public ThreadPoolTaskExecutor inventoryReconciliationTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(100);
        executor.setKeepAliveSeconds(60);
        executor.setThreadNamePrefix("inv-reconciliation-");
        executor.setWaitForTasksToCompleteOnShutdown(false);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        executor.initialize();
        return executor;
    }
}
