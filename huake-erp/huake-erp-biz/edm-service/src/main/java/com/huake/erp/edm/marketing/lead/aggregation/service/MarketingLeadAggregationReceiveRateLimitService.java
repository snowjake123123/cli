package com.huake.erp.edm.marketing.lead.aggregation.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.redis.util.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 线索聚合接收限流服务
 *
 * @author 杨海生
 * @since 2026-06-16
 */
@Slf4j
@Service
public class MarketingLeadAggregationReceiveRateLimitService {

    private static final String RATE_LIMIT_KEY_PREFIX = "marketing:lead:aggregation:receive:limit:";
    private static final String RATE_LIMIT_LOCK_KEY_PREFIX = "marketing:lead:aggregation:receive:limit:lock:";
    private static final long WINDOW_SECONDS = 60L;
    private static final long WINDOW_MILLIS = WINDOW_SECONDS * 1000L;
    private static final long KEY_EXPIRE_SECONDS = 120L;
    private static final int LOCK_RETRY_TIMES = 5;
    private static final long LOCK_RETRY_SLEEP_MILLIS = 50L;
    private static final long LOCK_TIMEOUT_SECONDS = 5L;

    @Value("${marketing.lead.aggregation.receive.rate-limit-per-minute:100}")
    private Integer limitPerMinute;

    public boolean tryAcquire(Long sourceId) {
        if (sourceId == null || limitPerMinute == null || limitPerMinute <= 0) {
            return true;
        }
        String rateLimitKey = buildRateLimitKey(sourceId);
        String lockKey = buildLockKey(sourceId);
        String lockValue = IdWorker.getIdStr();
        boolean locked = tryAcquireLock(lockKey, lockValue);
        if (!locked) {
            log.warn("线索聚合接收限流短锁获取失败, sourceId={}", sourceId);
            return false;
        }
        try {
            long now = System.currentTimeMillis();
            long windowStart = now - WINDOW_MILLIS;
            // 只保留最近 60 秒窗口内的请求票据，避免分钟边界双倍放行
            RedisUtil.zRemRangeByScore(rateLimitKey, 0, windowStart);
            long currentCount = RedisUtil.zCard(rateLimitKey);
            if (currentCount >= limitPerMinute) {
                return false;
            }
            String ticket = buildTicket(now);
            boolean added = RedisUtil.zAdd(rateLimitKey, ticket, now);
            if (!added) {
                log.warn("线索聚合接收限流票据写入失败, sourceId={}, ticket={}", sourceId, ticket);
                return false;
            }
            RedisUtil.setExpireByKey(rateLimitKey, KEY_EXPIRE_SECONDS);
            return true;
        } catch (Exception ex) {
            log.warn("线索聚合接收限流Redis异常, sourceId={}", sourceId, ex);
            return false;
        } finally {
            RedisUtil.unlock(lockKey, lockValue);
        }
    }

    private String buildRateLimitKey(Long sourceId) {
        return RATE_LIMIT_KEY_PREFIX + sourceId;
    }

    private String buildLockKey(Long sourceId) {
        return RATE_LIMIT_LOCK_KEY_PREFIX + sourceId;
    }

    private String buildTicket(long now) {
        return now + ":" + IdWorker.getIdStr();
    }

    private boolean tryAcquireLock(String lockKey, String lockValue) {
        for (int i = 0; i < LOCK_RETRY_TIMES; i++) {
            Boolean locked = RedisUtil.tryLock(lockKey, lockValue, LOCK_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (Boolean.TRUE.equals(locked)) {
                return true;
            }
            if (i < LOCK_RETRY_TIMES - 1) {
                try {
                    Thread.sleep(LOCK_RETRY_SLEEP_MILLIS);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
        }
        return false;
    }
}
