package com.huake.erp.edm.service.umail;

import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.concurrent.TimeUnit;

/**
 * UMail活动操作锁支持服务
 *
 * @author 杨海生
 * @since 2026-04-07
 */
@Slf4j
@Service
public class EdmUmailCampaignOperateLockSupportService {

    private static final long OPERATE_WAIT_SECONDS = 3L;
    private static final long OPERATE_LEASE_SECONDS = 300L;
    private static final long DISPATCH_WAIT_SECONDS = 0L;
    private static final long DISPATCH_LEASE_SECONDS = 120L;

    @Resource(name = "redissonClient")
    private RedissonClient redissonClient;

    /**
     * 获取活动操作锁，供暂停/恢复/结束串行执行
     */
    public RLock tryLockForOperate(Long campaignId) {
        return tryLock(campaignId, OPERATE_WAIT_SECONDS, OPERATE_LEASE_SECONDS);
    }

    /**
     * 获取活动分发锁，供创建UMail任务关键区复用
     */
    public RLock tryLockForDispatch(Long campaignId) {
        return tryLock(campaignId, DISPATCH_WAIT_SECONDS, DISPATCH_LEASE_SECONDS);
    }

    /**
     * 安静释放锁，只释放当前线程持有的锁
     */
    public void unlockQuietly(RLock lock) {
        if (lock == null) {
            return;
        }
        try {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        } catch (Exception e) {
            log.warn("UMail活动锁释放失败", e);
        }
    }

    /**
     * 统一生成活动锁key
     */
    public String buildLockKey(Long campaignId) {
        return RedisLockKeyEnum.UMAIL_CAMPAIGN_OPERATE_LOCK.getRealKey(campaignId);
    }

    /**
     * 按活动维度尝试获取可重入锁
     */
    private RLock tryLock(Long campaignId, long waitSeconds, long leaseSeconds) {
        if (campaignId == null || campaignId <= 0L) {
            return null;
        }
        String lockKey = buildLockKey(campaignId);
        RLock lock = redissonClient.getLock(lockKey);
        try {
            boolean locked = lock.tryLock(waitSeconds, leaseSeconds, TimeUnit.SECONDS);
            return locked ? lock : null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("UMail活动锁获取被中断: campaignId={}, lockKey={}", campaignId, lockKey, e);
            return null;
        } catch (Exception e) {
            log.error("UMail活动锁获取失败: campaignId={}, lockKey={}", campaignId, lockKey, e);
            return null;
        }
    }
}
