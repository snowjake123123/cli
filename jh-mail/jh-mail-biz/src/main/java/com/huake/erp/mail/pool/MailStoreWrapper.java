package com.huake.erp.mail.pool;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import javax.mail.MessagingException;
import javax.mail.Store;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 邮件Store连接包装器
 * 封装javax.mail.Store对象，提供连接状态管理和统计功能
 *
 * @author 杨海生
 * @since 2025-8-19
 */
@Slf4j
@Data
public class MailStoreWrapper {

    /**
     * 原始Store对象
     */
    private final Store store;

    /**
     * 连接创建时间
     */
    private final LocalDateTime createdTime;

    /**
     * 连接唯一标识
     */
    private final String connectionId;

    /**
     * 账户标识
     */
    private final long accountId;

    /**
     * 最后使用时间
     */
    private volatile LocalDateTime lastUsedTime;

    /**
     * 最后验证时间
     */
    private volatile LocalDateTime lastValidatedTime;

    /**
     * 使用次数
     */
    private final AtomicLong useCount = new AtomicLong(0);

    /**
     * 验证失败次数
     */
    private final AtomicInteger validationFailures = new AtomicInteger(0);

    /**
     * 连接是否被标记为无效
     */
    private volatile boolean invalid = false;

    /**
     * 连接是否正在使用中
     */
    private volatile boolean inUse = false;

    /**
     * 分布式许可ID（用于全局连接上限控制，可能为null）
     */
    private String permitId;

    /**
     * 品牌/host 维度（与许可绑定）
     */
    private String brand;

    /**
     * 构造函数
     *
     * @param store      Store对象
     * @param accountKey 账户标识
     */
    public MailStoreWrapper(Store store, long accountKey) {
        this.store = store;
        this.accountId = accountKey;
        this.createdTime = LocalDateTime.now();
        this.lastUsedTime = LocalDateTime.now();
        this.lastValidatedTime = LocalDateTime.now();
        this.connectionId = generateConnectionId();
    }

    /**
     * 生成连接唯一标识
     *
     * @return 连接ID
     */
    private String generateConnectionId() {
        return accountId + "_" + System.currentTimeMillis() + "_" + hashCode();
    }

    /**
     * 标记连接开始使用
     */
    public void markInUse() {
        this.inUse = true;
        this.lastUsedTime = LocalDateTime.now();
        this.useCount.incrementAndGet();
        log.debug("Connection {} marked as in use, total uses: {}", connectionId, useCount.get());
    }

    /**
     * 标记连接使用完毕
     */
    public void markNotInUse() {
        this.inUse = false;
        this.lastUsedTime = LocalDateTime.now();
        log.debug("Connection {} marked as not in use", connectionId);
    }

    /**
     * 验证连接是否有效
     *
     * @return 连接是否有效
     */
    public boolean isValid() {
        if (invalid || store == null) {
            return false;
        }

        try {
            // 检查Store是否连接
            boolean connected = store.isConnected();
            if (connected) {
                // 尝试获取默认文件夹来验证连接
                store.getDefaultFolder();
                lastValidatedTime = LocalDateTime.now();
                validationFailures.set(0);
                log.debug("Connection {} validation successful", connectionId);
                return true;
            } else {
                log.debug("Connection {} is not connected", connectionId);
                return false;
            }
        } catch (MessagingException e) {
            int failures = validationFailures.incrementAndGet();
            log.warn("Connection {} validation failed (attempt {}): {}", connectionId, failures, e.getMessage());

            // 连续验证失败超过3次，标记为无效
            if (failures >= 3) {
                markInvalid("Too many validation failures: " + failures);
            }
            return false;
        }
    }

    /**
     * 标记连接为无效
     *
     * @param reason 无效原因
     */
    public void markInvalid(String reason) {
        this.invalid = true;
        log.warn("Connection {} marked as invalid: {}", connectionId, reason);
    }

    /**
     * 关闭连接
     */
    public void close() {
        if (store != null && store.isConnected()) {
            try {
                store.close();
                log.debug("Connection {} closed successfully", connectionId);
            } catch (MessagingException e) {
                log.error("Error closing connection {}: {}", connectionId, e.getMessage());
            }
        }
    }

    /**
     * 检查连接是否空闲超时
     *
     * @param idleTimeoutMinutes 空闲超时时间（分钟）
     * @return 是否超时
     */
    public boolean isIdleTimeout(int idleTimeoutMinutes) {
        if (inUse) {
            return false;
        }
        return lastUsedTime.plusMinutes(idleTimeoutMinutes).isBefore(LocalDateTime.now());
    }

    /**
     * 检查连接是否存活超时
     *
     * @param maxLifetimeMinutes 最大存活时间（分钟）
     * @return 是否超时
     */
    public boolean isLifetimeTimeout(int maxLifetimeMinutes) {
        return createdTime.plusMinutes(maxLifetimeMinutes).isBefore(LocalDateTime.now());
    }

    /**
     * 获取连接存活时间（分钟）
     *
     * @return 存活时间
     */
    public long getLifetimeMinutes() {
        return java.time.Duration.between(createdTime, LocalDateTime.now()).toMinutes();
    }

    /**
     * 获取连接空闲时间（分钟）
     *
     * @return 空闲时间
     */
    public long getIdleMinutes() {
        return java.time.Duration.between(lastUsedTime, LocalDateTime.now()).toMinutes();
    }

    @Override
    public String toString() {
        return String.format("MailStoreWrapper{id=%s, account=%s, created=%s, lastUsed=%s, uses=%d, valid=%s, inUse=%s}",
                connectionId, accountId, createdTime, lastUsedTime, useCount.get(), !invalid, inUse);
    }
}
