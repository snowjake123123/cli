package com.huake.erp.mail.pool;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 邮件连接池统计信息
 *
 * @author 杨海生
 * @since 2025-8-19
 */
@Data
public class MailPoolStats {

    /**
     * 账户标识
     */
    private long accountId;

    /**
     * 连接池中活跃连接数
     */
    private int activeConnections;

    /**
     * 连接池中空闲连接数
     */
    private int idleConnections;

    /**
     * 连接池最大连接数
     */
    private int maxConnections;

    /**
     * 连接池最小空闲连接数
     */
    private int minIdleConnections;

    /**
     * 总共创建的连接数
     */
    private long totalCreatedConnections;

    /**
     * 总共销毁的连接数
     */
    private long totalDestroyedConnections;

    /**
     * 总共借用的连接数
     */
    private long totalBorrowedConnections;

    /**
     * 总共归还的连接数
     */
    private long totalReturnedConnections;

    /**
     * 连接池创建时间
     */
    private LocalDateTime poolCreatedTime;

    /**
     * 最后一次活动时间
     */
    private LocalDateTime lastActivityTime;

    /**
     * 平均连接获取时间（毫秒）
     */
    private double avgBorrowTime;

    /**
     * 最大连接获取时间（毫秒）
     */
    private long maxBorrowTime;

    /**
     * 连接验证失败次数
     */
    private long validationFailures;

    /**
     * 连接池是否健康
     */
    private boolean healthy;

    /**
     * 健康检查信息
     */
    private String healthMessage;

    /**
     * 获取总连接数（活跃+空闲）
     */
    public int getTotalConnections() {
        return activeConnections + idleConnections;
    }

    /**
     * 获取借用连接数（兼容方法名）
     */
    public long getBorrowedConnections() {
        return totalBorrowedConnections;
    }

    /**
     * 获取平均借用时间（兼容方法名）
     */
    public double getAverageBorrowTimeMs() {
        return avgBorrowTime;
    }

    /**
     * 获取验证失败次数（兼容方法名）
     */
    public long getValidationFailures() {
        return validationFailures;
    }
}
