package com.huake.erp.file.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * 历史附件修复使用有界后台队列，满载时拒绝提交，避免退回 HTTP 线程执行。
 *
 * @author 杨海生
 * @since 2026-11-01
 */
@Configuration
public class FileHistoryRepairExecutorConfig {

    /**
     * 创建历史附件专用异步线程池，不承接普通上传任务。
     *
     * @return 最多两个后台线程、排队二十个任务的执行器
     */
    @Bean(name = "fileHistoryRepairExecutor")
    public ThreadPoolTaskExecutor fileHistoryRepairExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(20);
        executor.setThreadNamePrefix("file-history-repair-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        return executor;
    }
}
