package com.huake.erp.mail.pool.impl;

import com.huake.erp.mail.pool.GlobalPermitManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RPermitExpirableSemaphore;
import org.redisson.api.RedissonClient;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 基于 Redisson 的全局连接许可管理器
 */
@Slf4j
@Component
@RequiredArgsConstructor(onConstructor_ = {@Lazy})
public class RedissonGlobalPermitManager implements GlobalPermitManager {

    private final RedissonClient redissonClient;

    private String semKey(Long accountId) {
        return "mail:sem:" + accountId;
    }

    // 实际Semaphore容量（已在Redis信号量里设置的令牌数）
    private String semCapKey(Long accountId) {
        return "mail:sem:" + accountId + ":cap:sem";
    }

    @Override
    public void ensureCapacity(Long accountId, int limit) {
        try {
            RPermitExpirableSemaphore sem = redissonClient.getPermitExpirableSemaphore(semKey(accountId));
            RBucket<Integer> semCap = redissonClient.getBucket(semCapKey(accountId));
            Integer currentSemCap = semCap.get();
            if (currentSemCap == null) {
                boolean ok = sem.trySetPermits(limit);
                if (!ok) {
                    // 已存在但未知，假设为0，然后按新增逻辑补足
                    currentSemCap = 0;
                } else {
                    semCap.set(limit);
                    log.debug("Init semaphore capacity accountId={} limit={}", accountId, limit);
                    return;
                }
            }
            int diff = limit - currentSemCap;
            if (diff > 0) {
                sem.addPermits(diff);
                semCap.set(limit);
                log.debug("Increase semaphore capacity accountId={} +{} => {}", accountId, diff, limit);
            } else if (diff < 0) {
                sem.addPermits(diff);
                semCap.set(limit);
                log.debug("Decrease semaphore capacity accountId={} +{} => {}", accountId, diff, limit);
            }
        } catch (Exception e) {
            log.warn("ensureCapacity failed accountId={} limit={} err={}", accountId, limit, e.getMessage());
        }
    }

    @Override
    public String acquire(Long accountId, long wait, TimeUnit waitUnit, long lease, TimeUnit leaseUnit) throws InterruptedException {
        RPermitExpirableSemaphore sem = redissonClient.getPermitExpirableSemaphore(semKey(accountId));
        try {
            //直接等待获取许可，然后设置租期
            String pid = sem.tryAcquire(wait, waitUnit);
            if (pid != null && lease > 0) {
                try {
                    sem.updateLeaseTime(pid, lease, leaseUnit);
                } catch (Exception e) {
                    // 设置租期失败则释放，避免泄漏
                    sem.release(pid);
                    return null;
                }
            }
            return pid;
        } catch (InterruptedException ie) {
            throw ie;
        } catch (Exception e) {
            log.warn("acquire failed accountId={} err={}", accountId, e.getMessage());
            return null;
        }
    }

    @Override
    public void release(Long accountId, String permitId) {
        if (permitId == null) {
            return;
        }

        try {
            redissonClient.getPermitExpirableSemaphore(semKey(accountId)).release(permitId);
        } catch (Exception e) {
            log.warn("release failed accountId={} pid={} err={}", accountId, permitId, e.getMessage());
        }
    }

    @Override
    public boolean renew(Long accountId, String permitId, long lease, TimeUnit unit) {
        if (permitId == null) {
            return false;
        }
        try {
            redissonClient.getPermitExpirableSemaphore(semKey(accountId))
                    .updateLeaseTime(permitId, lease, unit);
            return true;
        } catch (Exception e) {
            log.debug("renew failed accountId={} pid={} err={}", accountId, permitId, e.getMessage());
            return false;
        }
    }
}
