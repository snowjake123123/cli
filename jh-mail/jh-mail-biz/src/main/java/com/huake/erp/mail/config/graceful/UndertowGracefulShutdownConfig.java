package com.huake.erp.mail.config.graceful;

import com.huake.erp.mail.event.MailListenerWatchManager;
import io.undertow.UndertowOptions;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.apis.consumer.PushConsumer;
import org.apache.rocketmq.client.support.DefaultListenerContainer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.availability.AvailabilityChangeEvent;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.boot.web.embedded.undertow.UndertowServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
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
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Undertow优雅停机配置
 *
 * @author 杨海生
 * @since 2025-01-15
 */
@Slf4j
@Configuration
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class UndertowGracefulShutdownConfig implements
        WebServerFactoryCustomizer<UndertowServletWebServerFactory>,
        ApplicationListener<ContextClosedEvent> {

    private final GracefulShutdownProperties properties;
    private final NacosGracefulDeregisterService nacosGracefulDeregisterService;
    private final MailListenerWatchManager mailListenerWatchManager;
    private final ObjectProvider<DefaultListenerContainer> listenerContainerProvider;

    private final AtomicBoolean shutdownInitiated = new AtomicBoolean(false);
    private UndertowGracefulShutdownHandler shutdownHandler;

    @PostConstruct
    public void init() {
        if (properties.isEnabled()) {
            log.info("优雅停机已启用，Nacos重试次数={}, 重试间隔={}, 来源排空超时={}, 监听停止超时={}",
                    properties.getNacosRetryCount(), properties.getNacosRetryInterval(),
                    properties.getSourceDrainTimeout(), properties.getListenerStopTimeout());
        }
    }

    @Override
    public void customize(UndertowServletWebServerFactory factory) {
        if (!properties.isEnabled()) {
            return;
        }

        shutdownHandler = new UndertowGracefulShutdownHandler();
        factory.addDeploymentInfoCustomizers(deploymentInfo ->
                deploymentInfo.addInitialHandlerChainWrapper(shutdownHandler));
        factory.addBuilderCustomizers(builder -> {
            builder.setServerOption(UndertowOptions.ENABLE_STATISTICS, true);
            builder.setServerOption(UndertowOptions.RECORD_REQUEST_START_TIME, true);
        });
        log.info("Undertow优雅停机门禁已配置");
    }

    @Override
    public void onApplicationEvent(ContextClosedEvent event) {
        if (!properties.isEnabled() || !shutdownInitiated.compareAndSet(false, true)) {
            return;
        }

        long startTime = System.currentTimeMillis();
        log.info("接收到应用关闭事件，开始优雅停机流程");

        // 本机先拒绝新流量，防止Nacos注销传播期间仍有请求进入。
        AvailabilityChangeEvent.publish(event.getApplicationContext(), ReadinessState.REFUSING_TRAFFIC);
        if (shutdownHandler != null) {
            shutdownHandler.startShutdown();
        }

        // Nacos注销是第一项外部停机动作，NamingService保留到Spring最终销毁阶段。
        nacosGracefulDeregisterService.deregister();

        // MQ消费者和邮件监听器共享一个全局排空截止时间。
        drainTrafficSources();

        log.info("优雅停机前置协调完成，耗时={}ms，后续由Spring排空HTTP请求并销毁连接池",
                System.currentTimeMillis() - startTime);
    }

    /**
     * 并行停止MQ消费者和邮件监听器
     */
    private void drainTrafficSources() {
        List<DefaultListenerContainer> containers = listenerContainerProvider.orderedStream()
                .collect(Collectors.toList());
        List<Callable<Void>> tasks = new ArrayList<>(containers.size() + 1);
        List<String> taskNames = new ArrayList<>(containers.size() + 1);

        for (DefaultListenerContainer container : containers) {
            String containerName = container.getName();
            PushConsumer pushConsumer = container.getPushConsumer();

            // 先从Spring生命周期中摘除，避免后续再次串行关闭同一个消费者。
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
        }

        taskNames.add("mail-listener-watch-manager");
        tasks.add(() -> {
            closeMailListenerManager();
            return null;
        });

        AtomicInteger threadIndex = new AtomicInteger(0);
        ExecutorService shutdownExecutor = Executors.newFixedThreadPool(tasks.size(), runnable -> {
            Thread thread = new Thread(runnable, "mail-source-shutdown-" + threadIndex.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        });

        Duration timeout = properties.getSourceDrainTimeout();
        log.info("开始并行排空流量来源，MQ消费者数量={}, 总超时={}", containers.size(), timeout);
        try {
            List<Future<Void>> futures = shutdownExecutor.invokeAll(tasks, timeout.toMillis(), TimeUnit.MILLISECONDS);
            for (int i = 0; i < futures.size(); i++) {
                if (futures.get(i).isCancelled()) {
                    log.warn("流量来源排空超时，task={}", taskNames.get(i));
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("流量来源排空等待被中断");
        } finally {
            shutdownExecutor.shutdownNow();
        }
        log.info("流量来源并行排空阶段结束");
    }

    /**
     * 关闭单个RocketMQ消费者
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

    /**
     * 关闭邮件监听管理器
     */
    private void closeMailListenerManager() {
        long startTime = System.currentTimeMillis();
        try {
            mailListenerWatchManager.shutdown();
            log.info("邮件监听管理器关闭完成，cost={}ms", System.currentTimeMillis() - startTime);
        } catch (Exception e) {
            log.error("邮件监听管理器关闭失败，cost={}ms", System.currentTimeMillis() - startTime, e);
        }
    }

    /**
     * 是否正在停机
     */
    public boolean isShuttingDown() {
        return shutdownInitiated.get() || shutdownHandler != null && shutdownHandler.isShuttingDown();
    }

    /**
     * 获取近似活跃请求数，仅用于诊断
     */
    public int getActiveRequests() {
        return shutdownHandler != null ? shutdownHandler.getActiveRequests() : 0;
    }
}
