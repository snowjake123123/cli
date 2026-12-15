package com.huake.erp.common.config.agent;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.concurrent.Semaphore;

/**
 * AI Agent 账号级限流、写操作配额与单实例并发上限
 *
 * <p>计数按账号（同一账号的多个令牌合并），主服务与邮件服务共用同一组 Redis 键，一个账号的总预算不因服务或令牌数量放大。
 * 网关另有按令牌与全局总量的令牌桶，这里是进入业务服务后的第二道限制。Redis 不可用时放行并告警，不影响业务。</p>
 *
 * @author kian
 * @since 2026-10-22
 */
@Slf4j
@Component
public class AgentRateLimiter {

    /** 每分钟秒数 */
    private static final long SECONDS_PER_MINUTE = 60L;

    /** 分钟计数键保留时间（秒） */
    private static final long MINUTE_KEY_TTL = 120L;

    /** 日计数键保留时间（秒） */
    private static final long DAY_KEY_TTL = 2 * 24 * 3600L;

    /** 全景接口权重：一次请求约等于 3 次普通查询 */
    private static final int WEIGHT_OVERVIEW = 3;

    /** 检索接口权重：同时查团队与公海 */
    private static final int WEIGHT_SEARCH = 2;

    /** 每个账号每分钟请求预算（按权重计） */
    @Value("${agent.rate-limit.account-per-minute:60}")
    private long accountPerMinute;

    /** 每个账号每分钟写操作上限 */
    @Value("${agent.write-quota.per-minute:10}")
    private long writePerMinute;

    /** 每个账号每天写操作上限 */
    @Value("${agent.write-quota.per-day:200}")
    private long writePerDay;

    /** 单实例同时处理的 Agent 请求数 */
    private final Semaphore concurrency;

    /**
     * 构造限流器
     *
     * @param maxConcurrency 单实例并发上限
     */
    public AgentRateLimiter(@Value("${agent.concurrency.max-per-instance:20}") int maxConcurrency) {
        this.concurrency = new Semaphore(Math.max(1, maxConcurrency));
    }

    /**
     * 按请求路径计算权重
     *
     * @param uri 请求路径
     * @return 权重
     */
    public static int weight(String uri) {
        if (CharSequenceUtil.endWith(uri, "/overview")) {
            return WEIGHT_OVERVIEW;
        }
        if (CharSequenceUtil.endWith(uri, "/search")) {
            return WEIGHT_SEARCH;
        }
        return 1;
    }

    /**
     * 账号级每分钟计数
     *
     * @param accountId 账号 ID
     * @param weight    本次请求权重
     * @return 超限时需等待的秒数；未超限返回 0
     */
    public long acquireAccount(Long accountId, int weight) {
        if (accountId == null || weight <= 0) {
            return 0L;
        }
        long now = System.currentTimeMillis() / 1000L;
        String key = AgentCons.CACHE_RATE_ACCOUNT + accountId + ":" + now / SECONDS_PER_MINUTE;
        Long count = increment(key, weight, MINUTE_KEY_TTL);
        if (count != null && count > accountPerMinute) {
            return SECONDS_PER_MINUTE - now % SECONDS_PER_MINUTE;
        }
        return 0L;
    }

    /**
     * 写操作配额（确认执行时计数，预览不计）
     *
     * @param accountId 账号 ID
     * @return 超限时的错误码；未超限返回 null
     */
    public ErrorCodeModel acquireWrite(Long accountId) {
        if (accountId == null) {
            return null;
        }
        long minute = System.currentTimeMillis() / 1000L / SECONDS_PER_MINUTE;
        Long minuteCount = increment(AgentCons.CACHE_WRITE_MINUTE + accountId + ":" + minute, 1, MINUTE_KEY_TTL);
        if (minuteCount != null && minuteCount > writePerMinute) {
            return AgentErrorCode.WRITE_QUOTA_MINUTE;
        }
        String day = DateUtil.format(new Date(), DatePattern.PURE_DATE_PATTERN);
        Long dayCount = increment(AgentCons.CACHE_WRITE_DAY + accountId + ":" + day, 1, DAY_KEY_TTL);
        if (dayCount != null && dayCount > writePerDay) {
            return AgentErrorCode.WRITE_QUOTA_DAY;
        }
        return null;
    }

    /**
     * 写配额超限时的提示参数
     *
     * @param code 错误码
     * @return 参数
     */
    public Object writeQuotaArg(ErrorCodeModel code) {
        return code == AgentErrorCode.WRITE_QUOTA_DAY ? writePerDay : writePerMinute;
    }

    /**
     * 占用一个并发名额
     *
     * @return 是否占用成功
     */
    public boolean tryEnter() {
        return concurrency.tryAcquire();
    }

    /**
     * 释放并发名额
     */
    public void leave() {
        concurrency.release();
    }

    /**
     * 计数加 delta，首次创建时设置过期；Redis 异常时放行
     */
    private Long increment(String key, long delta, long ttlSeconds) {
        try {
            Long count = RedisUtil.strIncrement(key, delta);
            if (count != null && count == delta) {
                RedisUtil.setExpireByKey(key, ttlSeconds);
            }
            return count;
        } catch (Exception e) {
            log.warn("Agent限流计数失败，本次放行: key={}, error={}", key, e.getMessage());
            return null;
        }
    }
}
