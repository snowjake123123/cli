package com.huake.erp.job.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * 开发环境定时任务配置
 *
 * @author 杨海生
 * @since 2026-04-03
 */
@Profile("dev")
@EnableScheduling
@Configuration
public class JobDevScheduleConfig {

    /**
     * 本地分发任务单独使用线程池，避免调度线程被长任务占满
     *
     * @return 任务执行线程池
     */
    @Bean("umailCampaignLocalDispatchTaskExecutor")
    public ThreadPoolTaskExecutor umailCampaignLocalDispatchTaskExecutor() {
        ThreadPoolTaskExecutor taskExecutor = new ThreadPoolTaskExecutor();
        taskExecutor.setCorePoolSize(1);
        taskExecutor.setMaxPoolSize(1);
        taskExecutor.setQueueCapacity(0);
        taskExecutor.setKeepAliveSeconds(60);
        taskExecutor.setThreadNamePrefix("umail-local-dispatch-");
        taskExecutor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        taskExecutor.initialize();
        return taskExecutor;
    }
}
