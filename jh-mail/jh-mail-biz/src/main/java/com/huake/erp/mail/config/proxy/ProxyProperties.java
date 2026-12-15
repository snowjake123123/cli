package com.huake.erp.mail.config.proxy;


import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;
import org.springframework.stereotype.Component;

/**
 * 代理功能的核心配置。
 *
 * @author 杨海生
 * @since 2025年11月14日
 */
@Data
@Component
@ConfigurationProperties(prefix = "jh.proxy")
public class ProxyProperties {

    /**
     * 是否启用代理功能 (Starter)。
     */
    private boolean enabled = true;

    /**
     * 域名匹配相关配置 (决定哪些域名走代理)。
     */
    @NestedConfigurationProperty
    private DomainConfig domain = new DomainConfig();

    /**
     * SOCKS 代理配置。
     */
    @NestedConfigurationProperty
    private SocksConfig socks = new SocksConfig();
}
