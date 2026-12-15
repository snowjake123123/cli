package com.huake.erp.mail.config;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 邮件连接池配置类
 * 支持从YAML配置文件中读取连接池相关参数
 *
 * @author 杨海生
 * @since 2025-8-19
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "mail.pool")
public class MailPoolConfig {

    /**
     * 全局信号量租期（分钟），使用 RPermitExpirableSemaphore 时有效
     */
    private int permitLeaseMinutes = 5;

    /**
     * 许可续约间隔（秒），小于租期，避免过期
     */
    private int permitRenewIntervalSeconds = 120;

    /**
     * 是否启用邮件连接池
     */
    private boolean enabled = true;

    /**
     * 连接池最大连接数
     */
    private int maxTotal = 50;

    /**
     * 连接池最大空闲连接数
     */
    private int maxIdle = 10;

    /**
     * 连接池最小空闲连接数
     */
    private int minIdle = 2;

    /**
     * 获取连接时的最大等待时间（毫秒）
     */
    private long maxWaitMillis = 30000;

    /**
     * 连接空闲超时时间（分钟）
     */
    private int idleTimeoutMinutes = 30;

    /**
     * 连接最大生存时间（分钟）
     */
    private int maxLifetimeMinutes = 120;

    /**
     * 借用连接时是否进行验证
     */
    private boolean testOnBorrow = true;

    /**
     * 归还连接时是否进行验证
     */
    private boolean testOnReturn = false;

    /**
     * 空闲时是否进行验证
     */
    private boolean testWhileIdle = true;

    /**
     * 连接验证间隔时间（分钟）
     */
    private int validationIntervalMinutes = 5;

    /**
     * 连接池清理任务执行间隔（毫秒）
     */
    private long timeBetweenEvictionRunsMillis = 300000; // 5分钟

    /**
     * 每次清理任务检查的连接数
     */
    private int numTestsPerEvictionRun = 3;

    /**
     * 连接空闲多长时间后被清理（毫秒）
     */
    private long minEvictableIdleTimeMillis = 1800000; // 30分钟

    /**
     * 是否预加载连接池
     */
    private boolean preload = false;

    /**
     * 预加载连接数
     */
    private int preloadSize = 2;

    /**
     * 监控信息输出间隔（分钟）
     */
    private int monitorIntervalMinutes = 1;

    /**
     * 连接验证失败最大重试次数
     */
    private int maxRetryCount = 3;

    /**
     * 重试间隔时间（毫秒）
     */
    private long retryIntervalMillis = 1000;

    /**
     * 连接超时时间（毫秒）
     */
    private int connectionTimeout = 30000;

    /**
     * 读取超时时间（毫秒）
     */
    private int readTimeout = 30000;

    /**
     * 连接池关闭超时时间（秒）
     */
    private int shutdownTimeoutSeconds = 30;

    /**
     * 是否在连接池满时阻塞等待
     */
    private boolean blockWhenExhausted = true;

    /**
     * 是否启用LIFO（后进先出）模式
     */
    private boolean lifo = true;

    /**
     * 连接验证查询语句（用于测试连接有效性）
     */
    private String validationQuery = "NOOP";

    /**
     * 多品牌专属配置，绑定 mail.pool[0].*, mail.pool[1].* ...
     */
    private List<BrandPoolConfig> brand = new ArrayList<>();

    /**
     * 验证配置参数的有效性（适用于默认值）
     */
    public void validate() {
        if (maxTotal <= 0) {
            throw new IllegalArgumentException("maxTotal must be positive");
        }
        if (maxIdle < 0) {
            throw new IllegalArgumentException("maxIdle cannot be negative");
        }
        if (minIdle < 0) {
            throw new IllegalArgumentException("minIdle cannot be negative");
        }
        if (minIdle > maxIdle) {
            throw new IllegalArgumentException("minIdle cannot be greater than maxIdle");
        }
        if (maxIdle > maxTotal) {
            throw new IllegalArgumentException("maxIdle cannot be greater than maxTotal");
        }
        if (maxWaitMillis < 0) {
            throw new IllegalArgumentException("maxWaitMillis cannot be negative");
        }
        if (idleTimeoutMinutes <= 0) {
            throw new IllegalArgumentException("idleTimeoutMinutes must be positive");
        }
        if (maxLifetimeMinutes <= 0) {
            throw new IllegalArgumentException("maxLifetimeMinutes must be positive");
        }
        if (validationIntervalMinutes <= 0) {
            throw new IllegalArgumentException("validationIntervalMinutes must be positive");
        }
        if (connectionTimeout <= 0) {
            throw new IllegalArgumentException("connectionTimeout must be positive");
        }
        if (readTimeout <= 0) {
            throw new IllegalArgumentException("readTimeout must be positive");
        }
    }

    /**
     * 获取连接池名称
     */
    public String getPoolName(String accountKey) {
        return "MailPool-" + accountKey;
    }

    /**
     * 是否启用预加载
     */
    public boolean isPreloadEnabled() {
        return preload;
    }


    /**
     * 返回完整的 PoolProperties（把顶层默认属性转化为 PoolProperties）
     */
    public PoolProperties asDefaultPoolProperties() {
        PoolProperties p = new PoolProperties();
        p.setEnabled(this.enabled);
        p.setMaxTotal(this.maxTotal);
        p.setMaxIdle(this.maxIdle);
        p.setMinIdle(this.minIdle);
        p.setMaxWaitMillis(this.maxWaitMillis);
        p.setIdleTimeoutMinutes(this.idleTimeoutMinutes);
        p.setMaxLifetimeMinutes(this.maxLifetimeMinutes);
        p.setTestOnBorrow(this.testOnBorrow);
        p.setTestOnReturn(this.testOnReturn);
        p.setTestWhileIdle(this.testWhileIdle);
        p.setValidationIntervalMinutes(this.validationIntervalMinutes);
        p.setTimeBetweenEvictionRunsMillis(this.timeBetweenEvictionRunsMillis);
        p.setNumTestsPerEvictionRun(this.numTestsPerEvictionRun);
        p.setMinEvictableIdleTimeMillis(this.minEvictableIdleTimeMillis);
        p.setPreload(this.preload);
        p.setPreloadSize(this.preloadSize);
        p.setMonitorIntervalMinutes(this.monitorIntervalMinutes);
        p.setMaxRetryCount(this.maxRetryCount);
        p.setRetryIntervalMillis(this.retryIntervalMillis);
        p.setConnectionTimeout(this.connectionTimeout);
        p.setReadTimeout(this.readTimeout);
        p.setShutdownTimeoutSeconds(this.shutdownTimeoutSeconds);
        p.setBlockWhenExhausted(this.blockWhenExhausted);
        p.setLifo(this.lifo);
        p.setValidationQuery(this.validationQuery);
        return p;
    }

    /**
     * 根据 brand（如 imap.gmail.com）获取对应配置（完整 PoolProperties），如果不存在则使用默认配置
     * 支持 BrandPoolConfig.brand 为逗号分隔的多个 brand
     */
    public PoolProperties getConfigFor(String brand) {
        if (brand == null) {
            return asDefaultPoolProperties();
        }
        String lower = brand.toLowerCase(Locale.ROOT).trim();
        for (BrandPoolConfig b : this.brand) {
            if (b.getName() == null) {
                continue;
            }
            String[] arr = b.getName().split(",");
            for (String token : arr) {
                if (token.trim().equalsIgnoreCase(lower)) {
                    return merge(b, asDefaultPoolProperties());
                }
            }
        }
        return asDefaultPoolProperties();
    }

    /**
     * 将具体 BrandPoolConfig 覆盖到 base 上（仅当具体值非 null 时覆盖），返回合并结果
     */
    private PoolProperties merge(BrandPoolConfig specific, PoolProperties base) {
        PoolProperties merged = new PoolProperties();

        merged.setEnabled(specific.getEnabled() != null ? specific.getEnabled() : base.getEnabled());
        merged.setMaxTotal(specific.getMaxTotal() != null ? specific.getMaxTotal() : base.getMaxTotal());
        merged.setMaxIdle(specific.getMaxIdle() != null ? specific.getMaxIdle() : base.getMaxIdle());
        merged.setMinIdle(specific.getMinIdle() != null ? specific.getMinIdle() : base.getMinIdle());
        merged.setMaxWaitMillis(specific.getMaxWaitMillis() != null ? specific.getMaxWaitMillis() : base.getMaxWaitMillis());
        merged.setIdleTimeoutMinutes(specific.getIdleTimeoutMinutes() != null ? specific.getIdleTimeoutMinutes() : base.getIdleTimeoutMinutes());
        merged.setMaxLifetimeMinutes(specific.getMaxLifetimeMinutes() != null ? specific.getMaxLifetimeMinutes() : base.getMaxLifetimeMinutes());
        merged.setTestOnBorrow(specific.getTestOnBorrow() != null ? specific.getTestOnBorrow() : base.getTestOnBorrow());
        merged.setTestOnReturn(specific.getTestOnReturn() != null ? specific.getTestOnReturn() : base.getTestOnReturn());
        merged.setTestWhileIdle(specific.getTestWhileIdle() != null ? specific.getTestWhileIdle() : base.getTestWhileIdle());
        merged.setValidationIntervalMinutes(specific.getValidationIntervalMinutes() != null ? specific.getValidationIntervalMinutes() : base.getValidationIntervalMinutes());
        merged.setTimeBetweenEvictionRunsMillis(specific.getTimeBetweenEvictionRunsMillis() != null ? specific.getTimeBetweenEvictionRunsMillis() : base.getTimeBetweenEvictionRunsMillis());
        merged.setNumTestsPerEvictionRun(specific.getNumTestsPerEvictionRun() != null ? specific.getNumTestsPerEvictionRun() : base.getNumTestsPerEvictionRun());
        merged.setMinEvictableIdleTimeMillis(specific.getMinEvictableIdleTimeMillis() != null ? specific.getMinEvictableIdleTimeMillis() : base.getMinEvictableIdleTimeMillis());
        merged.setPreload(specific.getPreload() != null ? specific.getPreload() : base.getPreload());
        merged.setPreloadSize(specific.getPreloadSize() != null ? specific.getPreloadSize() : base.getPreloadSize());
        merged.setMonitorIntervalMinutes(specific.getMonitorIntervalMinutes() != null ? specific.getMonitorIntervalMinutes() : base.getMonitorIntervalMinutes());
        merged.setMaxRetryCount(specific.getMaxRetryCount() != null ? specific.getMaxRetryCount() : base.getMaxRetryCount());
        merged.setRetryIntervalMillis(specific.getRetryIntervalMillis() != null ? specific.getRetryIntervalMillis() : base.getRetryIntervalMillis());
        merged.setConnectionTimeout(specific.getConnectionTimeout() != null ? specific.getConnectionTimeout() : base.getConnectionTimeout());
        merged.setReadTimeout(specific.getReadTimeout() != null ? specific.getReadTimeout() : base.getReadTimeout());
        merged.setShutdownTimeoutSeconds(specific.getShutdownTimeoutSeconds() != null ? specific.getShutdownTimeoutSeconds() : base.getShutdownTimeoutSeconds());
        merged.setBlockWhenExhausted(specific.getBlockWhenExhausted() != null ? specific.getBlockWhenExhausted() : base.getBlockWhenExhausted());
        merged.setLifo(specific.getLifo() != null ? specific.getLifo() : base.getLifo());
        merged.setValidationQuery(Objects.requireNonNullElse(specific.getValidationQuery(), base.getValidationQuery()));

        return merged;
    }

    public int getMaxTotal(String host) {
        Integer v = getConfigFor(host).getMaxTotal();
        return v != null ? v : this.maxTotal;
    }

    public int getMaxIdle(String host) {
        Integer v = getConfigFor(host).getMaxIdle();
        return v != null ? v : this.maxIdle;
    }

    public int getMinIdle(String host) {
        Integer v = getConfigFor(host).getMinIdle();
        return v != null ? v : this.minIdle;
    }

    @Data
    public static class PoolProperties {
        private Boolean enabled;
        private Integer maxTotal;
        private Integer maxIdle;
        private Integer minIdle;
        private Long maxWaitMillis;
        private Integer idleTimeoutMinutes;
        private Integer maxLifetimeMinutes;
        private Boolean testOnBorrow;
        private Boolean testOnReturn;
        private Boolean testWhileIdle;
        private Integer validationIntervalMinutes;
        private Long timeBetweenEvictionRunsMillis;
        private Integer numTestsPerEvictionRun;
        private Long minEvictableIdleTimeMillis;
        private Boolean preload;
        private Integer preloadSize;
        private Integer monitorIntervalMinutes;
        private Integer maxRetryCount;
        private Long retryIntervalMillis;
        private Integer connectionTimeout;
        private Integer readTimeout;
        private Integer shutdownTimeoutSeconds;
        private Boolean blockWhenExhausted;
        private Boolean lifo;
        private String validationQuery;
    }

    @EqualsAndHashCode(callSuper = true)
    @Data
    public static class BrandPoolConfig extends PoolProperties {
        /**
         * 品牌标识，如 imap.gmail.com，支持逗号分隔多个
         */
        private String name;
    }
}
