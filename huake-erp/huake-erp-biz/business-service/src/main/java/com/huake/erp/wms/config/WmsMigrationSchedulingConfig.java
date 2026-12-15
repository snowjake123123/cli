package com.huake.erp.wms.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

/**
 * 历史迁移与库存补修共用的调度线程池配置。
 *
 * <p>Spring Boot 默认只为 {@code @Scheduled} 分配单线程。库存补修的成本结果交换
 * （{@code MigrationCostAutoTriggerRunner} 推送数百个结果分片）和全库编排都是同步长任务，
 * 一旦占用该唯一调度线程，{@code HistoricalInventoryRepairTaskService#heartbeat} 的
 * 30 秒心跳续期就会被饿死。执行中的大页（如组织 1749632932027936768 的成本页 7092 行）
 * 超过 5 分钟后被 {@code markStale} 误判为心跳过期，页提交时状态 CAS 失败整页回滚，
 * 随后又被重新领取、再次超时，形成永远处理不完的活锁。</p>
 *
 * <p>这里显式提供多线程调度器，让心跳续期与长任务互不阻塞；不改变任何任务的调度语义。</p>
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Slf4j
@Configuration
public class WmsMigrationSchedulingConfig {

    /**
     * 调度线程数：需同时容纳 worker 派发、心跳续期、全库编排与成本自动续跑四类任务。
     */
    private static final int SCHEDULER_POOL_SIZE = 8;

    /**
     * 覆盖 Spring Boot 默认单线程调度器，供全部 {@code @Scheduled} 方法共享。
     *
     * @return 多线程任务调度器
     */
    @Bean("taskScheduler")
    public ThreadPoolTaskScheduler taskScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(SCHEDULER_POOL_SIZE);
        scheduler.setThreadNamePrefix("sched-");
        scheduler.setWaitForTasksToCompleteOnShutdown(true);
        scheduler.setAwaitTerminationSeconds(30);
        scheduler.setErrorHandler(throwable -> log.error("定时任务执行异常", throwable));
        scheduler.initialize();
        log.info("历史迁移调度线程池已初始化，poolSize={}", SCHEDULER_POOL_SIZE);
        return scheduler;
    }
}
