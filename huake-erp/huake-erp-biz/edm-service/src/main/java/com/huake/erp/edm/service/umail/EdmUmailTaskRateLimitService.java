package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.redis.util.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * UMail建任务全局额度限流服务
 *
 * @author 杨海生
 * @since 2026-04-07
 */
@Slf4j
@Service
public class EdmUmailTaskRateLimitService {

    private static final String RATE_LIMIT_KEY_PREFIX = "edm:umail:dispatch:rate:";
    private static final String RATE_LIMIT_LOCK_KEY_PREFIX = "edm:umail:dispatch:rate:lock:";
    private static final String NO_LIMIT_TOKEN_PREFIX = "NO_LIMIT:";
    private static final int LOCK_RETRY_TIMES = 5;
    private static final long LOCK_RETRY_SLEEP_MILLIS = 50L;
    private static final long LOCK_TIMEOUT_SECONDS = 5L;

    @Value("${umail.username:default}")
    private String umailUsername;

    @Value("${umail.dispatch.rate-limit.limit-count:100}")
    private Integer limitCount;

    @Value("${umail.dispatch.rate-limit.window-seconds:3600}")
    private Integer windowSeconds;

    /**
     * 尝试占用一个UMail建任务额度
     */
    public EdmUmailTaskRateLimitResult tryAcquirePermit() {
        EdmUmailTaskRateLimitResult result = new EdmUmailTaskRateLimitResult();
        if (limitCount == null || limitCount <= 0 || windowSeconds == null || windowSeconds <= 0) {
            result.setAcquired(true);
            result.setPermitToken(NO_LIMIT_TOKEN_PREFIX + IdWorker.getIdStr());
            return result;
        }
        String lockValue = IdWorker.getIdStr();
        String lockKey = buildLockKey();
        boolean locked = tryAcquireLock(lockKey, lockValue);
        if (!locked) {
            log.warn("UMail建任务限流短锁获取失败，等待下次分发重试: account={}", resolveAccountKey());
            return result;
        }
        try {
            long now = System.currentTimeMillis();
            long windowStart = now - windowSeconds.longValue() * 1000L;
            String rateKey = buildRateKey();
            RedisUtil.zRemRangeByScore(rateKey, 0, windowStart);
            long currentCount = RedisUtil.zCard(rateKey);
            result.setCurrentWindowCount(currentCount);
            if (currentCount >= limitCount) {
                result.setRateLimitExhausted(true);
                result.setEarliestReleaseTime(resolveEarliestReleaseTime(rateKey));
                log.info("UMail建任务额度已耗尽: account={}, limitCount={}, windowSeconds={}, usedCount={}, earliestReleaseTime={}",
                        resolveAccountKey(), limitCount, windowSeconds, currentCount, result.getEarliestReleaseTime());
                return result;
            }
            String permitToken = buildPermitToken(now);
            boolean added = RedisUtil.zAdd(rateKey, permitToken, now);
            if (!added) {
                log.warn("UMail建任务额度票据写入失败，等待下次分发重试: account={}, permitToken={}",
                        resolveAccountKey(), permitToken);
                return result;
            }
            RedisUtil.setExpireByKey(rateKey, Math.max(windowSeconds.longValue() * 2, 60L));
            result.setAcquired(true);
            result.setPermitToken(permitToken);
            result.setCurrentWindowCount(currentCount + 1);
            return result;
        } finally {
            RedisUtil.unlock(lockKey, lockValue);
        }
    }

    /**
     * 在远端建任务前中断时释放已占用额度
     */
    public void releasePermit(String permitToken) {
        if (StrUtil.isBlank(permitToken) || permitToken.startsWith(NO_LIMIT_TOKEN_PREFIX)) {
            return;
        }
        RedisUtil.zRem(buildRateKey(), permitToken);
    }

    /**
     * 构造当前账号的全局额度key
     */
    private String buildRateKey() {
        return RATE_LIMIT_KEY_PREFIX + resolveAccountKey();
    }

    /**
     * 构造当前账号的短锁key
     */
    private String buildLockKey() {
        return RATE_LIMIT_LOCK_KEY_PREFIX + resolveAccountKey();
    }

    /**
     * 解析用于限流分桶的账号标识
     */
    private String resolveAccountKey() {
        return StrUtil.blankToDefault(StrUtil.trim(umailUsername), "default");
    }

    /**
     * 生成唯一额度票据，便于异常中断时回滚
     */
    private String buildPermitToken(long now) {
        return now + ":" + IdWorker.getIdStr();
    }

    /**
     * 获取锁失败时做短暂重试，减少多实例并发下的误判
     */
    private boolean tryAcquireLock(String lockKey, String lockValue) {
        for (int i = 0; i < LOCK_RETRY_TIMES; i++) {
            Boolean locked = RedisUtil.tryLock(lockKey, lockValue, LOCK_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (Boolean.TRUE.equals(locked)) {
                return true;
            }
            if (i < LOCK_RETRY_TIMES - 1) {
                try {
                    Thread.sleep(LOCK_RETRY_SLEEP_MILLIS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
        }
        return false;
    }

    /**
     * 计算当前窗口最早释放额度的时间，便于日志排查
     */
    private Long resolveEarliestReleaseTime(String rateKey) {
        Set<ZSetOperations.TypedTuple<Object>> tuples = RedisUtil.zRangeWithScores(rateKey, 0, 0);
        if (CollUtil.isEmpty(tuples)) {
            return null;
        }
        ZSetOperations.TypedTuple<Object> tuple = tuples.iterator().next();
        if (tuple == null || tuple.getScore() == null) {
            return null;
        }
        return tuple.getScore().longValue() + windowSeconds.longValue() * 1000L;
    }
}
