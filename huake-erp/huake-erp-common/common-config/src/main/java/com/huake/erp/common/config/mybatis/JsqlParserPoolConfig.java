package com.huake.erp.common.config.mybatis;

import com.baomidou.mybatisplus.extension.parser.JsqlParserGlobal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * MyBatis-Plus JSqlParser 解析线程池调优
 *
 * <p>背景：MyBatis-Plus 3.5.9 起，{@code TenantLineInnerInterceptor}、分页等插件的 SQL 改写
 * 不再在调用线程直接解析，而是提交到全局共享的固定线程池执行，并带超时等待。</p>
 *
 * <p>框架默认参数（jar 内核实，3.5.14 / 3.5.17 完全一致）：
 * <ul>
 *     <li>线程数 {@code DEFAULT_THREAD_SIZE = (availableProcessors() + 1) / 2}，2C 容器只有 1 个线程</li>
 *     <li>队列 {@link LinkedBlockingQueue} 无界，任务只堆积不拒绝</li>
 *     <li>等待超时取 JSqlParser 的 {@code Feature.timeOut}，默认约 6 秒</li>
 * </ul>
 * 业务侧每条 SQL 都要经过多租户拦截器解析，并发一高任务立即排满队列，
 * 后续请求排队到超时后抛 {@code TimeoutException}，被框架包装成
 * {@code MybatisPlusException: Failed to process, Error SQL}，表现为接口长时间无响应或 500。</p>
 *
 * <p>处理方式：启动时用「足够线程 + 有界队列 + 调用线程兜底」的线程池替换默认池。
 * 队列满时降级为调用线程自行解析（{@link RejectedExecutionHandler}），
 * 宁可让个别请求慢一点，也绝不因为排队超时把请求打挂。</p>
 *
 * <p>可配置项（不配则按 CPU 自动计算）：
 * <pre>
 * huake.mybatis.jsqlparser.pool.enabled=true
 * huake.mybatis.jsqlparser.pool.threads=0            # 0=自动，取 max(16, CPU*4) 且不超过 64
 * huake.mybatis.jsqlparser.pool.queue-capacity=4096
 * </pre>
 *
 * @author 苗朝府
 * @since 2026-10-29
 */
@Slf4j
@Configuration
@ConditionalOnProperty(name = "huake.mybatis.jsqlparser.pool.enabled", havingValue = "true", matchIfMissing = true)
public class JsqlParserPoolConfig implements DisposableBean {

    /**
     * 线程名前缀，与框架默认保持一致，便于 jstack 直接检索
     */
    private static final String THREAD_NAME_PREFIX = "mybatis-jsqlParser-";

    /**
     * 线程数下限：CPU 核数少的容器也要给足并发，否则退化成串行
     */
    private static final int MIN_THREADS = 16;

    /**
     * 线程数上限：避免大规格机器开启过多线程带来上下文切换开销
     */
    private static final int MAX_THREADS = 64;

    /**
     * 每核线程数，SQL 解析属于 CPU 密集型，留出一定 IO 等待余量
     */
    private static final int THREADS_PER_CPU = 4;

    /**
     * 默认队列容量。队列不宜过大：排在前面的任务越多，队尾任务等待越久，
     * 一旦超过解析超时时间就会失败，有界小队列可以让降级更早发生
     */
    private static final int DEFAULT_QUEUE_CAPACITY = 4096;

    /**
     * 停机等待时间，单位秒
     */
    private static final long SHUTDOWN_AWAIT_SECONDS = 5L;

    @Value("${huake.mybatis.jsqlparser.pool.threads:0}")
    private int configuredThreads;

    @Value("${huake.mybatis.jsqlparser.pool.queue-capacity:" + DEFAULT_QUEUE_CAPACITY + "}")
    private int queueCapacity;

    private ThreadPoolExecutor executor;

    /**
     * 降级（队列满、由调用线程执行）累计次数，用于观测解析压力
     */
    private final AtomicLong fallbackCount = new AtomicLong();

    @PostConstruct
    public void init() {
        if (this.executor != null) {
            log.debug("JSqlParser 解析线程池已初始化，跳过重复初始化");
            return;
        }
        int cpu = Runtime.getRuntime().availableProcessors();
        int threads = resolveThreads(cpu);
        int capacity = queueCapacity > 0 ? queueCapacity : DEFAULT_QUEUE_CAPACITY;

        AtomicInteger seq = new AtomicInteger();
        ThreadFactory threadFactory = runnable -> {
            Thread thread = new Thread(runnable, THREAD_NAME_PREFIX + seq.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };

        ThreadPoolExecutor pool = new ThreadPoolExecutor(
                threads, threads,
                0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(capacity),
                threadFactory,
                this::fallbackToCallerThread);

        this.executor = pool;
        // 覆盖框架默认线程池：getExecutorService() 优先返回被显式设置过的实例
        JsqlParserGlobal.setExecutorService(pool);

        log.info("JSqlParser 解析线程池已初始化：threads={}（CPU={}，来源={}），queueCapacity={}；"
                        + "框架默认线程数为 (CPU+1)/2 且队列无界，高并发下会排队超时",
                threads, cpu, configuredThreads > 0 ? "配置指定" : "自动计算", capacity);
    }

    /**
     * 队列满时的兜底策略：直接在当前（调用）线程解析
     *
     * <p>相比默认的无界队列，这里牺牲吞吐换取「不失败」——
     * 调用线程本来就在等这次解析，自己执行只是慢一点，不会抛超时异常。</p>
     *
     * @param runnable 待执行的解析任务
     * @param pool     当前线程池
     */
    private void fallbackToCallerThread(Runnable runnable, ThreadPoolExecutor pool) {
        long total = fallbackCount.incrementAndGet();
        // 按 1、2、4、8…… 采样打印，避免高峰期日志被刷爆
        if ((total & (total - 1)) == 0L) {
            log.warn("JSqlParser 解析池已满，降级到调用线程执行：active={}, queueSize={}, completed={}, 累计降级={}",
                    pool.getActiveCount(), pool.getQueue().size(), pool.getCompletedTaskCount(), total);
        }
        runnable.run();
    }

    /**
     * 计算实际使用线程数
     *
     * @param cpu 可用 CPU 核数
     * @return 线程数
     */
    private int resolveThreads(int cpu) {
        if (configuredThreads > 0) {
            return configuredThreads;
        }
        return resolveAutoThreads(cpu);
    }

    /**
     * 自动线程数：max(下限, CPU * 每核线程数)，并以上限封顶
     *
     * @param cpu 可用 CPU 核数
     * @return 线程数
     */
    private int resolveAutoThreads(int cpu) {
        int threads = Math.max(MIN_THREADS, cpu * THREADS_PER_CPU);
        return Math.min(threads, MAX_THREADS);
    }

    @Override
    public void destroy() {
        if (executor == null) {
            return;
        }
        // 先停止接收新任务，把已排队的解析执行完，避免停机瞬间出现失败请求
        executor.shutdown();
        try {
            if (!executor.awaitTermination(SHUTDOWN_AWAIT_SECONDS, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("JSqlParser 解析线程池已关闭，累计降级次数={}", fallbackCount.get());
    }
}
