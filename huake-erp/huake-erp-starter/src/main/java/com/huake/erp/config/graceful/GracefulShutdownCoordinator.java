package com.huake.erp.config.graceful;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.apis.consumer.PushConsumer;
import org.apache.rocketmq.client.support.DefaultListenerContainer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.availability.AvailabilityChangeEvent;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import javax.annotation.PostConstruct;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 主服务优雅停机协调器
 *
 * @author 杨海生
 * @since 2026-07-21
 */
@Slf4j
@Configuration
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class GracefulShutdownCoordinator implements ApplicationListener<ContextClosedEvent> {

    private final GracefulShutdownProperties properties;
    private final NacosGracefulDeregisterService nacosGracefulDeregisterService;
    private final GracefulShutdownFilter gracefulShutdownFilter;
    private final ObjectProvider<DefaultListenerContainer> listenerContainerProvider;
    private final ApplicationContext applicationContext;

    private final AtomicBoolean shutdownInitiated = new AtomicBoolean(false);

    /**
     * 输出优雅停机配置
     */
    @PostConstruct
    public void init() {
        if (properties.isEnabled()) {
            log.info("主服务优雅停机已启用，Nacos重试次数={}, 重试间隔={}, MQ排空超时={}",
                    properties.getNacosRetryCount(), properties.getNacosRetryInterval(),
                    properties.getSourceDrainTimeout());
        }
    }

    /**
     * 协调主Web上下文停机，忽略Feign等子上下文关闭事件
     *
     * @param event 上下文关闭事件
     */
    @Override
    public void onApplicationEvent(ContextClosedEvent event) {
        if (!properties.isEnabled() || event.getApplicationContext() != applicationContext
                || !(event.getApplicationContext() instanceof ServletWebServerApplicationContext)
                || !shutdownInitiated.compareAndSet(false, true)) {
            return;
        }

        long startTime = System.currentTimeMillis();
        log.info("接收到主服务关闭事件，开始优雅停机流程");

        // 先拒绝新流量，再执行外部注销和消息消费者排空。
        AvailabilityChangeEvent.publish(event.getApplicationContext(), ReadinessState.REFUSING_TRAFFIC);
        gracefulShutdownFilter.startShutdown();
        nacosGracefulDeregisterService.deregister();
        drainMessageConsumers();

        log.info("主服务优雅停机前置协调完成，耗时={}ms，后续由Spring排空HTTP请求并销毁连接池",
                System.currentTimeMillis() - startTime);
    }

    /**
     * 在统一截止时间内并行关闭RocketMQ消费者
     */
    private void drainMessageConsumers() {
        List<DefaultListenerContainer> containers = listenerContainerProvider.orderedStream()
                .collect(Collectors.toList());
        List<Callable<Void>> tasks = new ArrayList<>(containers.size());
        List<String> taskNames = new ArrayList<>(containers.size());

        for (DefaultListenerContainer container : containers) {
            String containerName = container.getName();
            try {
                PushConsumer pushConsumer = container.getPushConsumer();

                // 从Spring后续销毁流程中摘除，避免再次串行关闭同一个消费者。
                container.setRunning(false);
                container.setPushConsumer(null);
                if (pushConsumer == null) {
                    log.info("MQ消费者无需关闭，container={}", containerName);
                    continue;
                }

                taskNames.add(containerName);
                tasks.add(() -> {
                    closePushConsumer(containerName, pushConsumer);
                    return null;
                });
            } catch (RuntimeException e) {
                log.error("准备关闭MQ消费者失败，container={}", containerName, e);
            }
        }

        if (tasks.isEmpty()) {
            log.info("未找到需要关闭的MQ消费者");
            return;
        }

        // 通过ThreadPoolExecutor显式创建线程池，规避Executors可能导致的OOM风险
        AtomicInteger threadIndex = new AtomicInteger(0);
        int poolSize = tasks.size();
        ExecutorService shutdownExecutor = new ThreadPoolExecutor(
                poolSize,
                poolSize,
                0L,
                TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(poolSize),
                runnable -> {
                    Thread thread = new Thread(runnable, "main-mq-shutdown-" + threadIndex.incrementAndGet());
                    thread.setDaemon(true);
                    return thread;
                },
                new ThreadPoolExecutor.AbortPolicy());

        Duration timeout = properties.getSourceDrainTimeout();
        log.info("开始并行关闭MQ消费者，消费者数量={}, 总超时={}", tasks.size(), timeout);
        try {
            List<Future<Void>> futures = shutdownExecutor.invokeAll(
                    tasks, timeout.toMillis(), TimeUnit.MILLISECONDS);
            for (int i = 0; i < futures.size(); i++) {
                if (futures.get(i).isCancelled()) {
                    log.warn("MQ消费者关闭超时，container={}", taskNames.get(i));
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("MQ消费者关闭等待被中断");
        } finally {
            shutdownExecutor.shutdownNow();
        }
        log.info("MQ消费者并行关闭阶段结束");
    }

    /**
     * 关闭单个RocketMQ消费者
     *
     * @param containerName 容器名称
     * @param pushConsumer  消费者
     */
    private void closePushConsumer(String containerName, PushConsumer pushConsumer) {
        long startTime = System.currentTimeMillis();
        log.info("开始关闭MQ消费者，container={}", containerName);
        try {
            pushConsumer.close();
            log.info("MQ消费者关闭完成，container={}, cost={}ms",
                    containerName, System.currentTimeMillis() - startTime);
        } catch (Exception e) {
            log.error("MQ消费者关闭失败，container={}, cost={}ms",
                    containerName, System.currentTimeMillis() - startTime, e);
        }
    }
}
