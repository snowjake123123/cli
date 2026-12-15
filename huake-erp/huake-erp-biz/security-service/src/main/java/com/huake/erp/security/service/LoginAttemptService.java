package com.huake.erp.security.service;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 登录防爆破：账号维度失败计数 + 阶梯临时锁定（安全报告 P0-4 后续加固，方案三）。
 *
 * <p>与网关 {@code LoginRateLimitGlobalFilter} 的 IP 维度限流并行、互不替代：
 * IP 层挡脚本化高速撞库，本服务按<b>账号</b>精确锁定，防止单账号被定向暴力猜解，
 * 同时解决"公司 NAT 出口共用 IP，一人输错全员被锁"的误伤问题。</p>
 *
 * <p>阶梯规则（累计失败次数 → 锁定时长，自动解锁）：</p>
 * <pre>
 *   3 次失败  → 锁定 60 秒
 *   5 次失败  → 锁定 300 秒
 *   8 次失败  → 锁定 1800 秒
 *   12 次失败 → 锁定 7200 秒（封顶，此后每次失败续锁）
 * </pre>
 *
 * <p>计数窗口：失败计数 Key 采用滑动 TTL（默认 30 分钟），持续失败计数不清，
 * 因此锁定期结束后再失败会命中更高档位——攻击者无法通过"等解锁"重置进度；
 * 登录<b>成功</b>即清零，正常用户无感知。</p>
 *
 * <p>Redis 结构：</p>
 * <ul>
 *   <li>{@code jh_erp:ten:login_fail_count:{username}} → 累计失败次数（TTL=窗口）</li>
 *   <li>{@code jh_erp:ten:login_lock:{username}} → 1（TTL=当前档位锁定剩余时长）</li>
 * </ul>
 *
 * @author workbuddy
 * @since 2026-11-04
 */
@Slf4j
@Component
public class LoginAttemptService {

    /** 阶梯档位：累计失败次数 */
    private static final int[] TIER_COUNTS = {3, 5, 8, 12};

    /** 阶梯档位：对应的锁定时长（秒），与 TIER_COUNTS 一一对应 */
    private static final long[] TIER_LOCK_SECONDS = {60, 300, 1800, 7200};

    /** 封顶档位（TIER_COUNTS 最高档）触发后的续锁时长（秒） */
    private static final long MAX_TIER_LOCK_SECONDS = TIER_LOCK_SECONDS[TIER_LOCK_SECONDS.length - 1];

    /** 失败计数滑动窗口（秒） */
    private static final long FAIL_WINDOW_SECONDS = 1800;

    /** 需要人机验证的失败次数阈值（方案二：中阶失败前置验证码） */
    private static final int CAPTCHA_THRESHOLD = 3;

    /** 用户名规范化后的最大长度，超长截断，防止超长输入打爆 Redis key */
    private static final int MAX_USERNAME_LENGTH = 128;

    @Value("${security.login-throttle.enabled:true}")
    private boolean enabled;

    /**
     * 规范化用户名：trim + 小写，统一计数维度（登录名大小写不敏感）。
     */
    private String normalize(String username) {
        if (CharSequenceUtil.isBlank(username)) {
            return null;
        }
        String trimmed = username.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        String lowered = trimmed.toLowerCase();
        return lowered.length() > MAX_USERNAME_LENGTH ? lowered.substring(0, MAX_USERNAME_LENGTH) : lowered;
    }

    /**
     * 查询账号剩余锁定秒数。
     *
     * @param username 登录账号
     * @return 剩余锁定秒数，0 表示未锁定
     */
    public long lockedSeconds(String username) {
        if (!enabled) {
            return 0L;
        }
        String normalized = normalize(username);
        if (normalized == null) {
            return 0L;
        }
        try {
            Long ttl = RedisUtil.getKeyTtl(SecCacheKey.LOGIN_LOCK + normalized);
            // -2=key 不存在，-1=无过期时间（理论不出现），均视为未锁定
            if (ttl == null || ttl < 0) {
                return 0L;
            }
            return ttl;
        } catch (Exception e) {
            // Redis 异常时放行（fail-open），不阻断登录主流程
            log.error("查询登录锁定状态失败，放行: username={}", normalized, e);
            return 0L;
        }
    }

    /**
     * 记录一次登录失败，达到阶梯阈值时设置锁定。
     *
     * @param username 登录账号
     */
    public void recordFailure(String username) {
        if (!enabled) {
            return;
        }
        String normalized = normalize(username);
        if (normalized == null) {
            return;
        }
        try {
            String countKey = SecCacheKey.LOGIN_FAIL_COUNT + normalized;
            Long count = RedisUtil.strIncrement(countKey);
            RedisUtil.setExpireByKey(countKey, FAIL_WINDOW_SECONDS);
            if (count == null) {
                return;
            }
            long lockSeconds = resolveLockSeconds(count);
            if (lockSeconds > 0) {
                RedisUtil.strSet(SecCacheKey.LOGIN_LOCK + normalized, 1, lockSeconds);
                log.warn("登录失败达到阶梯阈值，锁定账号: username={}, 累计失败={} 次, 锁定={}s",
                        mask(normalized), count, lockSeconds);
            }
        } catch (Exception e) {
            // Redis 异常时跳过计数（fail-open），不阻断登录主流程
            log.error("记录登录失败次数失败: username={}", mask(normalize(username)), e);
        }
    }

    /**
     * 登录成功后清零失败计数与锁定状态。
     *
     * @param username 登录账号
     */
    public void clear(String username) {
        String normalized = normalize(username);
        if (normalized == null) {
            return;
        }
        try {
            RedisUtil.delete(SecCacheKey.LOGIN_FAIL_COUNT + normalized);
            RedisUtil.delete(SecCacheKey.LOGIN_LOCK + normalized);
        } catch (Exception e) {
            log.error("清零登录失败计数失败: username={}", mask(normalized), e);
        }
    }

    /**
     * 是否需要人机验证（累计失败次数达到验证码阈值）。
     *
     * @param username 登录账号
     * @return true=登录请求必须携带有效验证码
     */
    public boolean captchaRequired(String username) {
        if (!enabled) {
            return false;
        }
        String normalized = normalize(username);
        if (normalized == null) {
            return false;
        }
        try {
            Object count = RedisUtil.strGet(SecCacheKey.LOGIN_FAIL_COUNT + normalized);
            return count != null && Integer.parseInt(String.valueOf(count)) >= CAPTCHA_THRESHOLD;
        } catch (Exception e) {
            log.error("查询登录失败次数失败，不要求验证码: username={}", mask(normalized), e);
            return false;
        }
    }

    /**
     * 按累计失败次数解析锁定时长：跨过档位即返回对应时长；达到封顶档后每次失败都续锁。
     */
    private long resolveLockSeconds(long count) {
        if (count >= TIER_COUNTS[TIER_COUNTS.length - 1]) {
            return MAX_TIER_LOCK_SECONDS;
        }
        for (int i = TIER_COUNTS.length - 2; i >= 0; i--) {
            if (count == TIER_COUNTS[i]) {
                return TIER_LOCK_SECONDS[i];
            }
        }
        return 0L;
    }

    /**
     * 日志脱敏：手机号/邮箱打码后输出。
     */
    private String mask(String username) {
        if (CharSequenceUtil.isBlank(username) || username.length() <= 4) {
            return "***";
        }
        return username.charAt(0) + "***" + username.substring(username.length() - 2);
    }
}
