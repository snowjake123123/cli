package com.huake.erp.common.config;

import com.huake.erp.model.base.constants.CommonConstants;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * @author xiaokang
 * @since 2022-12-08
 */
@Configuration
@Slf4j
public class ThreadPoolConfig {

    private static final int CORE_POOL_SIZE = 12;
    private static final int MAX_POOL_SIZE = 24;
    private static final int QUEUE_CAPACITY = 100;
    private static final int KEEP_ALIVE_SECONDS = 300;

    private final MeterRegistry meterRegistry;

    public ThreadPoolConfig(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    /**
     * 自定义线程池
     *
     * @return {@link ThreadPoolTaskExecutor}
     */
    @Bean(name = "threadPoolTaskExecutor")
    @Primary
    public ThreadPoolTaskExecutor threadPoolTaskExecutor() {
        MyThreadPoolTaskExecutor threadPoolTaskExecutor = new MyThreadPoolTaskExecutor();
        threadPoolTaskExecutor.setCorePoolSize(CORE_POOL_SIZE);
        threadPoolTaskExecutor.setMaxPoolSize(MAX_POOL_SIZE);
        threadPoolTaskExecutor.setQueueCapacity(QUEUE_CAPACITY);
        threadPoolTaskExecutor.setKeepAliveSeconds(KEEP_ALIVE_SECONDS);
        threadPoolTaskExecutor.setThreadNamePrefix(CommonConstants.COMMON_THREAD_POOL_PREFIX);
        // 等待所有任务结束后再关闭线程池
        threadPoolTaskExecutor.setWaitForTasksToCompleteOnShutdown(true);
        threadPoolTaskExecutor.setTaskDecorator(new TransmitTaskDecorator());
        // 线程拒绝策略 谁提交谁执行
        threadPoolTaskExecutor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 允许核心线程超时关闭，避免无任务时占用资源
        threadPoolTaskExecutor.setAllowCoreThreadTimeOut(true);
        threadPoolTaskExecutor.initialize();

        // 手动注册指标
        registerThreadPoolMetrics(threadPoolTaskExecutor, "threadPoolTaskExecutor");
        return threadPoolTaskExecutor;
    }

    /**
     * 本位币切换专用线程池，投递失败由持久化计划和定时补扫兜底。
     *
     * @return 有界且不会在提交线程执行任务的线程池
     */
    @Bean(name = "baseCurrencySwitchTaskExecutor")
    public ThreadPoolTaskExecutor baseCurrencySwitchTaskExecutor() {
        MyThreadPoolTaskExecutor executor = new MyThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(QUEUE_CAPACITY);
        executor.setKeepAliveSeconds(60);
        executor.setThreadNamePrefix("base-currency-switch-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setTaskDecorator(new TransmitTaskDecorator());
        // 队列满时直接拒绝，保存请求不得执行预检、等待或重算。
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        executor.setAllowCoreThreadTimeOut(true);
        executor.initialize();
        registerThreadPoolMetrics(executor, "baseCurrencySwitchTaskExecutor");
        return executor;
    }

    /**
     * 邮箱有效性校验线程池
     *
     * @return {@link ThreadPoolTaskExecutor}
     */
    @Bean(name = "mailVerifyPoolTaskExecutor")
    public ThreadPoolTaskExecutor mailVerifyPoolTaskExecutor() {
        MyThreadPoolTaskExecutor threadPoolTaskExecutor = new MyThreadPoolTaskExecutor();
        threadPoolTaskExecutor.setCorePoolSize(CORE_POOL_SIZE);
        threadPoolTaskExecutor.setMaxPoolSize(MAX_POOL_SIZE);
        threadPoolTaskExecutor.setQueueCapacity(QUEUE_CAPACITY);
        threadPoolTaskExecutor.setKeepAliveSeconds(KEEP_ALIVE_SECONDS);
        threadPoolTaskExecutor.setThreadNamePrefix(CommonConstants.MAIL_THREAD_POOL_VERIFY_PREFIX);
        // 等待所有任务结束后再关闭线程池
        threadPoolTaskExecutor.setWaitForTasksToCompleteOnShutdown(true);
        threadPoolTaskExecutor.setTaskDecorator(new TransmitTaskDecorator());
        // 线程拒绝策略 谁提交谁执行
        threadPoolTaskExecutor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 允许核心线程超时关闭，避免无任务时占用资源
        threadPoolTaskExecutor.setAllowCoreThreadTimeOut(true);
        threadPoolTaskExecutor.initialize();

        // 手动注册指标
        registerThreadPoolMetrics(threadPoolTaskExecutor, "mailVerifyPoolTaskExecutor");
        return threadPoolTaskExecutor;
    }


    @Bean(name = "messageTaskExecutor")
    public ThreadPoolTaskExecutor messageTaskExecutor() {
        MyThreadPoolTaskExecutor threadPoolTaskExecutor = new MyThreadPoolTaskExecutor();
        threadPoolTaskExecutor.setCorePoolSize(CORE_POOL_SIZE);
        threadPoolTaskExecutor.setMaxPoolSize(MAX_POOL_SIZE);
        threadPoolTaskExecutor.setQueueCapacity(QUEUE_CAPACITY);
        threadPoolTaskExecutor.setKeepAliveSeconds(KEEP_ALIVE_SECONDS);
        threadPoolTaskExecutor.setThreadNamePrefix(CommonConstants.MESSAGE_THREAD_POOL_PREFIX);
        // 等待所有任务结束后再关闭线程池
        threadPoolTaskExecutor.setWaitForTasksToCompleteOnShutdown(true);
        threadPoolTaskExecutor.setTaskDecorator(new TransmitTaskDecorator());
        // 线程拒绝策略 谁提交谁执行
        threadPoolTaskExecutor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 允许核心线程超时关闭，避免无任务时占用资源
        threadPoolTaskExecutor.setAllowCoreThreadTimeOut(true);
        threadPoolTaskExecutor.initialize();
        // 手动注册指标
        registerThreadPoolMetrics(threadPoolTaskExecutor, "messageTaskExecutor");
        return threadPoolTaskExecutor;
    }

    /**
     * UMail活动本地分发触发线程池
     *
     * @return {@link ThreadPoolTaskExecutor}
     */
    @Bean(name = "umailCampaignDispatchTriggerExecutor")
    public ThreadPoolTaskExecutor umailCampaignDispatchTriggerExecutor() {
        MyThreadPoolTaskExecutor threadPoolTaskExecutor = new MyThreadPoolTaskExecutor();
        threadPoolTaskExecutor.setCorePoolSize(1);
        threadPoolTaskExecutor.setMaxPoolSize(1);
        threadPoolTaskExecutor.setQueueCapacity(100);
        threadPoolTaskExecutor.setKeepAliveSeconds(60);
        threadPoolTaskExecutor.setThreadNamePrefix("umail-dispatch-trigger-");
        // 等待所有任务结束后再关闭线程池
        threadPoolTaskExecutor.setWaitForTasksToCompleteOnShutdown(true);
        threadPoolTaskExecutor.setTaskDecorator(new TransmitTaskDecorator());
        // 队列满时直接拒绝，避免将耗时逻辑退回到请求线程
        threadPoolTaskExecutor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        // 允许核心线程超时关闭，避免无任务时占用资源
        threadPoolTaskExecutor.setAllowCoreThreadTimeOut(true);
        threadPoolTaskExecutor.initialize();
        // 手动注册指标
        registerThreadPoolMetrics(threadPoolTaskExecutor, "umailCampaignDispatchTriggerExecutor");
        return threadPoolTaskExecutor;
    }

    /**
     * 邮件专用
     *
     * @return {@link ThreadPoolTaskExecutor}
     */
    @Bean(name = "mailThreadPoolTaskExecutor")
    public ThreadPoolTaskExecutor mailThreadPoolTaskExecutor() {
        MyThreadPoolTaskExecutor threadPoolTaskExecutor = new MyThreadPoolTaskExecutor();
        threadPoolTaskExecutor.setCorePoolSize(CORE_POOL_SIZE * 2);
        threadPoolTaskExecutor.setMaxPoolSize(MAX_POOL_SIZE * 2);
        threadPoolTaskExecutor.setQueueCapacity(QUEUE_CAPACITY * 2);
        threadPoolTaskExecutor.setKeepAliveSeconds(KEEP_ALIVE_SECONDS);
        threadPoolTaskExecutor.setThreadNamePrefix(CommonConstants.MAIL_THREAD_POOL_PREFIX);
        threadPoolTaskExecutor.setWaitForTasksToCompleteOnShutdown(true);
        threadPoolTaskExecutor.setTaskDecorator(new TransmitTaskDecorator());
        // 线程拒绝策略 谁提交谁执行
        threadPoolTaskExecutor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 允许核心线程超时关闭，避免无任务时占用资源
        threadPoolTaskExecutor.setAllowCoreThreadTimeOut(true);
        threadPoolTaskExecutor.initialize();
        // 手动注册指标
        registerThreadPoolMetrics(threadPoolTaskExecutor, "mailThreadPoolTaskExecutor");
        return threadPoolTaskExecutor;
    }

    /**
     * 临时-邮件专用
     *
     * @return {@link ThreadPoolTaskExecutor}
     */
    @Bean(name = "mailTempTaskExecutor")
    public ThreadPoolTaskExecutor mailTempTaskExecutor() {
        MyThreadPoolTaskExecutor threadPoolTaskExecutor = new MyThreadPoolTaskExecutor();
        threadPoolTaskExecutor.setCorePoolSize(CORE_POOL_SIZE * 2);
        threadPoolTaskExecutor.setMaxPoolSize(MAX_POOL_SIZE * 2);
        threadPoolTaskExecutor.setQueueCapacity(QUEUE_CAPACITY * 2);
        threadPoolTaskExecutor.setKeepAliveSeconds(KEEP_ALIVE_SECONDS);
        threadPoolTaskExecutor.setThreadNamePrefix(CommonConstants.MAIL_THREAD_POOL_PREFIX);
        threadPoolTaskExecutor.setWaitForTasksToCompleteOnShutdown(true);
        threadPoolTaskExecutor.setTaskDecorator(new TransmitTaskDecorator());
        // 线程拒绝策略 谁提交谁执行
        threadPoolTaskExecutor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 允许核心线程超时关闭，避免无任务时占用资源
        threadPoolTaskExecutor.setAllowCoreThreadTimeOut(true);
        threadPoolTaskExecutor.initialize();
        // 手动注册指标
        registerThreadPoolMetrics(threadPoolTaskExecutor, "mailTempTaskExecutor");
        return threadPoolTaskExecutor;
    }


    private void registerThreadPoolMetrics(ThreadPoolTaskExecutor executor, String name) {
        ExecutorService executorService = executor.getThreadPoolExecutor();

        // 注册核心指标
        Gauge.builder("thread_pool_active_count", executorService, es -> ((ThreadPoolExecutor) es).getActiveCount())
                .tag("name", name)
                .description("活跃线程数")
                .register(meterRegistry);

        Gauge.builder("thread_pool_max_size", executorService, es -> ((ThreadPoolExecutor) es).getMaximumPoolSize())
                .tag("name", name)
                .description("最大线程数")
                .register(meterRegistry);

        Gauge.builder("thread_pool_core_size", executorService, es -> ((ThreadPoolExecutor) es).getCorePoolSize())
                .tag("name", name)
                .description("核心线程数")
                .register(meterRegistry);

        Gauge.builder("thread_pool_queue_size", executorService, es -> ((ThreadPoolExecutor) es).getQueue().size())
                .tag("name", name)
                .description("队列大小")
                .register(meterRegistry);

        Gauge.builder("thread_pool_queue_capacity", executorService, es -> ((ThreadPoolExecutor) es).getQueue().remainingCapacity())
                .tag("name", name)
                .description("队列剩余容量")
                .register(meterRegistry);

        Gauge.builder("thread_pool_completed_task_count", executorService, es -> ((ThreadPoolExecutor) es).getCompletedTaskCount())
                .tag("name", name)
                .description("已完成任务数")
                .register(meterRegistry);

        Gauge.builder("thread_pool_task_count", executorService, es -> ((ThreadPoolExecutor) es).getTaskCount())
                .tag("name", name)
                .description("总任务数")
                .register(meterRegistry);
    }


    /**
     * 解析邮件专用线程池
     *
     * @return {@link ThreadPoolTaskExecutor}
     */
    @Bean(name = "mailParseExecutor")
    public ThreadPoolTaskExecutor mailParseExecutor() {
        MyThreadPoolTaskExecutor threadPoolTaskExecutor = new MyThreadPoolTaskExecutor();
        threadPoolTaskExecutor.setCorePoolSize(120); // 240 - 40
        threadPoolTaskExecutor.setMaxPoolSize(240); // 480 - 160
        threadPoolTaskExecutor.setQueueCapacity(10000); // 20000 - 10000
        threadPoolTaskExecutor.setKeepAliveSeconds(KEEP_ALIVE_SECONDS);
        threadPoolTaskExecutor.setThreadNamePrefix(CommonConstants.VIR_POOL_PARSE);
        threadPoolTaskExecutor.setWaitForTasksToCompleteOnShutdown(true);
        threadPoolTaskExecutor.setTaskDecorator(new TransmitTaskDecorator());
        // 线程拒绝策略 谁提交谁执行
        threadPoolTaskExecutor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 允许核心线程超时关闭，避免无任务时占用资源
        threadPoolTaskExecutor.setAllowCoreThreadTimeOut(true);
        threadPoolTaskExecutor.initialize();

        // 手动注册指标
        registerThreadPoolMetrics(threadPoolTaskExecutor, "mailParseExecutor");
        return threadPoolTaskExecutor;
    }

    /**
     * 异步获取用户专用
     *
     * @return {@link ThreadPoolTaskExecutor}
     */
    @Bean(name = "virThreadPoolExecutor")
    public ThreadPoolTaskExecutor virThreadPoolExecutor() {
        MyThreadPoolTaskExecutor threadPoolTaskExecutor = new MyThreadPoolTaskExecutor();
        threadPoolTaskExecutor.setCorePoolSize(CORE_POOL_SIZE * 2);
        threadPoolTaskExecutor.setMaxPoolSize(MAX_POOL_SIZE * 2);
        threadPoolTaskExecutor.setQueueCapacity(QUEUE_CAPACITY * 2);
        threadPoolTaskExecutor.setKeepAliveSeconds(KEEP_ALIVE_SECONDS);
        threadPoolTaskExecutor.setThreadNamePrefix(CommonConstants.VIR_THREAD_POOL_PREFIX);
        threadPoolTaskExecutor.setWaitForTasksToCompleteOnShutdown(true);
        threadPoolTaskExecutor.setTaskDecorator(new TransmitTaskDecorator());
        // 线程拒绝策略 谁提交谁执行
        threadPoolTaskExecutor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 允许核心线程超时关闭，避免无任务时占用资源
        threadPoolTaskExecutor.setAllowCoreThreadTimeOut(true);
        threadPoolTaskExecutor.initialize();

        // 手动注册指标
        registerThreadPoolMetrics(threadPoolTaskExecutor, "virThreadPoolExecutor");
        return threadPoolTaskExecutor;
    }

    /**
     * 文件上传下载专用线程池
     *
     * @return {@link ThreadPoolTaskExecutor}
     */
    @Bean(name = "fileUploadExecutor")
    public ThreadPoolTaskExecutor fileUploadExecutor() {
        MyThreadPoolTaskExecutor threadPoolTaskExecutor = new MyThreadPoolTaskExecutor();
        // IO密集型任务，线程数可以多一些
        threadPoolTaskExecutor.setCorePoolSize(CORE_POOL_SIZE * 2);
        threadPoolTaskExecutor.setMaxPoolSize(MAX_POOL_SIZE * 2);
        threadPoolTaskExecutor.setQueueCapacity(QUEUE_CAPACITY * 10);
        threadPoolTaskExecutor.setKeepAliveSeconds(60);
        threadPoolTaskExecutor.setThreadNamePrefix("file-upload-pool-");
        // 等待所有任务结束后再关闭线程池
        threadPoolTaskExecutor.setWaitForTasksToCompleteOnShutdown(true);
        threadPoolTaskExecutor.setTaskDecorator(new TransmitTaskDecorator());
        // 线程拒绝策略 谁提交谁执行
        threadPoolTaskExecutor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 允许核心线程超时关闭，避免无任务时占用资源
        threadPoolTaskExecutor.setAllowCoreThreadTimeOut(true);
        threadPoolTaskExecutor.initialize();

        // 手动注册指标
        registerThreadPoolMetrics(threadPoolTaskExecutor, "fileUploadExecutor");
        return threadPoolTaskExecutor;
    }

}
