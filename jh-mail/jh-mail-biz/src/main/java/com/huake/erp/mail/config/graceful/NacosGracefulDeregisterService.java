package com.huake.erp.mail.config.graceful;

import com.alibaba.cloud.nacos.NacosDiscoveryProperties;
import com.alibaba.cloud.nacos.NacosServiceManager;
import com.alibaba.cloud.nacos.registry.NacosAutoServiceRegistration;
import com.alibaba.cloud.nacos.registry.NacosRegistration;
import com.alibaba.nacos.api.exception.NacosException;
import com.alibaba.nacos.api.naming.NamingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Nacos优雅注销服务
 *
 * @author 杨海生
 * @since 2026-07-21
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NacosGracefulDeregisterService {

    private final ObjectProvider<NacosAutoServiceRegistration> autoServiceRegistrationProvider;
    private final ObjectProvider<NacosServiceManager> nacosServiceManagerProvider;
    private final ObjectProvider<NacosRegistration> nacosRegistrationProvider;
    private final GracefulShutdownProperties properties;

    private final AtomicBoolean deregistered = new AtomicBoolean(false);

    /**
     * 从Nacos注销当前实例，但保留NamingService供在途任务继续执行服务发现
     *
     * @return 是否注销成功
     */
    public boolean deregister() {
        if (deregistered.get()) {
            log.info("Nacos实例已完成优雅注销，跳过重复处理");
            return true;
        }

        NacosAutoServiceRegistration autoServiceRegistration;
        NacosServiceManager nacosServiceManager;
        NacosRegistration nacosRegistration;
        try {
            autoServiceRegistration = autoServiceRegistrationProvider.getIfAvailable();
            nacosServiceManager = nacosServiceManagerProvider.getIfAvailable();
            nacosRegistration = nacosRegistrationProvider.getIfAvailable();
        } catch (Exception e) {
            log.error("获取Nacos注册组件失败，继续执行停机流程", e);
            return false;
        }
        if (autoServiceRegistration == null || nacosServiceManager == null || nacosRegistration == null) {
            log.warn("未找到完整的Nacos注册组件，跳过主动注销");
            return false;
        }
        if (!autoServiceRegistration.isRunning()) {
            log.info("Nacos实例未注册或已注销，无需重复处理");
            return true;
        }

        NacosDiscoveryProperties discoveryProperties = nacosRegistration.getNacosDiscoveryProperties();
        NamingService namingService;
        try {
            namingService = nacosServiceManager.getNamingService();
        } catch (Exception e) {
            log.error("获取Nacos NamingService失败，继续执行停机流程", e);
            return false;
        }
        int retryCount = properties.getNacosRetryCount();
        Duration retryInterval = properties.getNacosRetryInterval();
        long totalStartTime = System.currentTimeMillis();

        for (int attempt = 1; attempt <= retryCount; attempt++) {
            long attemptStartTime = System.currentTimeMillis();
            try {
                log.info("开始从Nacos注销实例，attempt={}/{}, service={}, group={}, cluster={}, address={}:{}",
                        attempt, retryCount, nacosRegistration.getServiceId(), discoveryProperties.getGroup(),
                        discoveryProperties.getClusterName(), nacosRegistration.getHost(), nacosRegistration.getPort());
                namingService.deregisterInstance(nacosRegistration.getServiceId(), discoveryProperties.getGroup(),
                        nacosRegistration.getHost(), nacosRegistration.getPort(), discoveryProperties.getClusterName());
                deregistered.set(true);
                log.info("Nacos实例注销成功，attempt={}/{}, attemptCost={}ms, totalCost={}ms",
                        attempt, retryCount, System.currentTimeMillis() - attemptStartTime,
                        System.currentTimeMillis() - totalStartTime);
                return true;
            } catch (NacosException e) {
                log.warn("Nacos实例注销失败，attempt={}/{}, cost={}ms, error={}",
                        attempt, retryCount, System.currentTimeMillis() - attemptStartTime, e.getMessage());
                if (attempt < retryCount && !waitBeforeRetry(retryInterval)) {
                    break;
                }
            } catch (RuntimeException e) {
                log.warn("Nacos实例注销发生运行时异常，attempt={}/{}, cost={}ms, error={}",
                        attempt, retryCount, System.currentTimeMillis() - attemptStartTime, e.getMessage());
                if (attempt < retryCount && !waitBeforeRetry(retryInterval)) {
                    break;
                }
            }
        }

        log.error("Nacos实例在{}次尝试后仍未注销成功，继续执行停机流程，实例将由心跳超时机制清理，总耗时={}ms",
                retryCount, System.currentTimeMillis() - totalStartTime);
        return false;
    }

    /**
     * 等待下一次注销重试
     */
    private boolean waitBeforeRetry(Duration retryInterval) {
        if (retryInterval.isZero()) {
            return true;
        }
        try {
            Thread.sleep(retryInterval.toMillis());
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Nacos注销重试等待被中断");
            return false;
        }
    }
}
