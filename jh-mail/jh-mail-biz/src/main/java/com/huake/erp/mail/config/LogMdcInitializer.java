package com.huake.erp.mail.config;

import com.alibaba.cloud.nacos.NacosDiscoveryProperties;
import org.slf4j.MDC;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 日志MDC初始化
 *
 * @author xiaokang
 * @since 2025-08-15
 */
@Component
public class LogMdcInitializer {

    @Resource
    private NacosDiscoveryProperties nacosDiscoveryProperties;

    /**
     * 初始化MDC
     */
    @EventListener(ApplicationStartedEvent.class)
    public void initMdc() {
        // 将节点名称放入MDC，键为"spring.cloud.nacos.discovery.metadata.node-name"
        MDC.put("nodeName", nacosDiscoveryProperties.getMetadata().get("node-name"));
    }

}
