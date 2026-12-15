package com.huake.erp.common.redis.util;

import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.common.redis.exception.RedisClientException;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;

import java.util.concurrent.TimeUnit;

/**
 * redis分布式锁等高阶用法
 *
 * @author xiaokang
 * @since 2023-03-28
 */
@Slf4j
@SuppressWarnings(value = "all")
public final class RedissonUtil {

    private RedissonUtil() {
    }

    private static RedissonClient redissonClient() {
        return SpringUtil.getBean("redissonClient");
    }


    /**
     * 带超时的锁
     *
     * @param lockKey key
     * @param timeout 超时时间 单位：秒
     * @return #{@link RLock}
     */
    public static RLock lock(String lockKey, int timeout) {
        return lock(lockKey, timeout, TimeUnit.SECONDS);
    }

    /**
     * 带超时的锁
     *
     * @param lockKey key
     * @param timeout 超时时间
     * @param unit    时间单位
     * @return #{@link RLock}
     */
    public static RLock lock(String lockKey, int timeout, TimeUnit unit) {
        RLock lock = redissonClient().getLock(lockKey);
        try {
            lock.lock(timeout, unit);
            return lock;
        } catch (Exception e) {
            log.error("Redis Lock failed! lockKey = {}", lockKey, e);
            throw new RedisClientException("Redis Lock failed");
        }
    }


    /**
     * 尝试获取锁
     *
     * @param lockKey   key
     * @param waitTime  最多等待时间
     * @param leaseTime 上锁后自动释放锁时间
     *                  默认时间单位：秒
     * @return true or false
     */
    public static boolean tryLock(String lockKey, int waitTime, int leaseTime) {
        return tryLock(lockKey, waitTime, leaseTime, TimeUnit.SECONDS);
    }

    /**
     * 立即尝试获取锁，不等待，使用 Redisson watchdog 自动续期。
     *
     * @param lockKey key
     * @return true 表示获取成功，false 表示锁已被其他线程持有
     */
    public static boolean tryLock(String lockKey) {
        RLock lock = redissonClient().getLock(lockKey);
        try {
            return lock.tryLock();
        } catch (Exception e) {
            log.error("try lock failed, lockKey={}", lockKey, e);
            throw new RedisClientException("Redis Lock failed", e);
        }
    }

    /**
     * 尝试获取锁，使用 Redisson watchdog 自动续期，适合请求级长事务场景。
     *
     * @param lockKey  key
     * @param waitTime 最多等待时间
     * @param unit     时间单位
     * @return true or false
     */
    public static boolean tryLock(String lockKey, int waitTime, TimeUnit unit) {
        RLock lock = redissonClient().getLock(lockKey);
        try {
            return lock.tryLock(waitTime, unit);
        } catch (InterruptedException e) {
            log.error("try lock failed lockKey{}", lockKey, e);
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * 尝试获取锁
     *
     * @param lockKey   key
     * @param waitTime  最多等待时间
     * @param leaseTime 上锁后自动释放锁时间
     * @param unit      时间单位
     * @return true or false
     */
    public static boolean tryLock(String lockKey, int waitTime, int leaseTime, TimeUnit unit) {
        RLock lock = redissonClient().getLock(lockKey);
        try {
            return lock.tryLock(waitTime, leaseTime, unit);
        } catch (InterruptedException e) {
            log.error("try lock failed lockKey{}", lockKey, e);
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * 释放锁
     *
     * @param lockKey key
     */
    public static void unlock(String lockKey) {
        RLock lock = redissonClient().getLock(lockKey);
        // 释放锁,判断要解锁的key是否已被锁定并且是否被当前线程保持
        if (lock.isLocked() && lock.isHeldByCurrentThread()) {
            lock.unlock();
        }
    }

}
