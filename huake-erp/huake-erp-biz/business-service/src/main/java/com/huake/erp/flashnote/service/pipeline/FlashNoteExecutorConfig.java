package com.huake.erp.flashnote.service.pipeline;

import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SimpleUserContextHolder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * AI 云记后台处理的线程池：有界，随容器启停；停机时等在跑的那一步跑完（最多等一会儿），
 * 没跑完的由租约到期后别的实例接手。
 *
 * <p>工作线程禁止继承父线程的 {@code InheritableThreadLocal}/{@code TransmittableThreadLocal}，
 * 并在每次任务执行前后解绑安全与请求上下文，彻底杜绝后台切换单据创建人身份时污染触发请求的 HTTP 线程。</p>
 *
 * @author kian
 * @since 2026-11-20
 */
@Configuration
public class FlashNoteExecutorConfig {
    /**
     * 处理线程数：抽音轨、声纹分析都比较吃 CPU 和内存，不放太多
     */
    private static final int WORKERS = 3;
    private static final int QUEUE = 100;
    private static final int SHUTDOWN_WAIT_SECONDS = 30;

    /**
     * 处理线程池。队列满了直接丢弃：任务状态都在库里，下一轮扫库会再捡起来。
     *
     * @return 线程池
     */
    @Bean
    public ThreadPoolTaskExecutor flashNoteExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        AtomicInteger seq = new AtomicInteger(1);
        executor.setThreadFactory(runnable -> {
            // JDK 17 inheritThreadLocals=false：新线程绝不继承 HTTP 请求线程的 SecurityContext / TTL 引用
            Thread thread = new Thread(null, runnable, "flash-note-" + seq.getAndIncrement(), 0, false);
            thread.setDaemon(true);
            return thread;
        });
        executor.setTaskDecorator(runnable -> () -> {
            clearThreadContexts();
            try {
                runnable.run();
            } finally {
                clearThreadContexts();
            }
        });
        executor.setCorePoolSize(WORKERS);
        executor.setMaxPoolSize(WORKERS);
        executor.setPrestartAllCoreThreads(true);
        executor.setQueueCapacity(QUEUE);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.DiscardPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(SHUTDOWN_WAIT_SECONDS);
        return executor;
    }

    static void clearThreadContexts() {
        RequestContextHolder.resetRequestAttributes();
        SecurityContextHolder.clearContext();
        HuakeSecurityContextHolder.clearContext();
        HuakeSecurityContextHolder.clearRequestContext();
        SimpleUserContextHolder.clearContext();
    }
}
