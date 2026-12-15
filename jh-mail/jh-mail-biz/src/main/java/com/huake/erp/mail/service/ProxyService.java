package com.huake.erp.mail.service;

import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.mail.config.proxy.ProxyProperties;
import com.huake.erp.mail.config.proxy.SocksConfig;
import com.huake.erp.mail.util.DomainPatternMatcher;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.annotation.PostConstruct;
import java.util.Locale;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
@RequiredArgsConstructor
public class ProxyService {

    private final ProxyProperties proxyProperties;
    /**
     * 按协议缓存代理配置，避免重复构建。
     * key 例如：imap / pop3 / smtp
     */
    private final ConcurrentMap<String, Properties> proxyCache = new ConcurrentHashMap<>();
    private DomainPatternMatcher domainPatternMatcher;

    public static Properties getProxyProperties(MailAuthInfo authInfo) {
        ProxyService proxyService = SpringUtil.getBean(ProxyService.class);
        return proxyService.getProperties(authInfo);
    }

    public static Properties getProxyProperties(String host, String protocol) {
        ProxyService proxyService = SpringUtil.getBean(ProxyService.class);
        return proxyService.getProperties(host, protocol);
    }

    @PostConstruct
    public void init() {
        domainPatternMatcher = new DomainPatternMatcher();
        if (proxyProperties.getDomain().getDomains() != null) {
            domainPatternMatcher.updatePatterns(proxyProperties.getDomain().getDomains());
        }
    }

    public Properties getProperties(String host, String protocol) {

        // 匹配域名，不匹配则返回空配置
        if (!domainPatternMatcher.matches(host)) {
            return new Properties();
        }

        if (!StringUtils.hasText(protocol)) {
            return new Properties();
        }

        String cacheKey = protocol.toLowerCase(Locale.ROOT);

        // 如果缓存中已经有该协议的代理配置，则克隆后直接返回，避免外部修改缓存对象
        Properties cached = proxyCache.get(cacheKey);
        if (cached != null && !cached.isEmpty()) {
            return (Properties) cached.clone();
        }

        // 首次构建或缓存为空时，创建代理配置
        Properties built = buildProxyProperties(protocol);
        // 只有包含代理配置时才放入缓存
        if (!built.isEmpty()) {
            proxyCache.put(cacheKey, (Properties) built.clone());
        }
        return built;
    }

    /**
     * 获取代理属性
     */
    public Properties getProperties(MailAuthInfo authInfo) {
        return getProperties(authInfo.getHost(), authInfo.getProtocol());
    }

    /**
     * 组装代理参数
     */
    private Properties buildProxyProperties(String protocol) {
        Properties properties = new Properties();
        if (!StringUtils.hasText(protocol)) {
            return properties;
        }

        String normalizedProtocol = protocol.toLowerCase(Locale.ROOT);
        String keyPrefix = "mail." + normalizedProtocol + ".proxy";

        // 1. 如果系统属性中已经存在对应协议的代理配置，则优先复用
        Properties systemProperties = System.getProperties();
        String existingHost = systemProperties.getProperty(keyPrefix + ".host");
        if (StringUtils.hasText(existingHost)) {
            properties.setProperty(keyPrefix + ".host", existingHost);

            String existingUser = systemProperties.getProperty(keyPrefix + ".user");
            if (StringUtils.hasText(existingUser)) {
                properties.setProperty(keyPrefix + ".user", existingUser);
            }

            String existingPassword = systemProperties.getProperty(keyPrefix + ".password");
            if (StringUtils.hasText(existingPassword)) {
                properties.setProperty(keyPrefix + ".password", existingPassword);
            }

            return properties;
        }

        SocksConfig socksConfig = proxyProperties.getSocks();

        // 没有配置 SOCKS 代理，直接返回空配置
        if (socksConfig == null || !StringUtils.hasText(socksConfig.getHost()) || socksConfig.getPort() <= 0) {
            return properties;
        }

        String hostValue = socksConfig.getHost() + ":" + socksConfig.getPort();
        properties.setProperty(keyPrefix + ".host", hostValue);

        if (StringUtils.hasText(socksConfig.getUsername())) {
            properties.setProperty(keyPrefix + ".user", socksConfig.getUsername());
        }

        if (StringUtils.hasText(socksConfig.getPassword())) {
            properties.setProperty(keyPrefix + ".password", socksConfig.getPassword());
        }

        return properties;
    }
}
