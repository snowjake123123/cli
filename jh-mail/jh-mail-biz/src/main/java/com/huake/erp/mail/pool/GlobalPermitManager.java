package com.huake.erp.mail.pool;

import java.util.concurrent.TimeUnit;

/**
 * 全局连接许可管理器，基于分布式信号量控制跨服务的连接上限
 * @author 杨海生
 * @since 2025年11月17日
 */
public interface GlobalPermitManager {

    /**
     * 确保信号量容量等于 limit（动态增减）
     */
    void ensureCapacity(Long accountId, int limit);

    /**
     * 申请许可（带租期）
     *
     * @return 许可ID；失败返回null
     */
    String acquire(Long accountId, long wait, TimeUnit waitUnit, long lease, TimeUnit leaseUnit) throws InterruptedException;

    /**
     * 释放许可
     */
    void release(Long accountId, String permitId);

    /**
     * 续约许可租期
     */
    boolean renew(Long accountId, String permitId, long lease, TimeUnit unit);

}
