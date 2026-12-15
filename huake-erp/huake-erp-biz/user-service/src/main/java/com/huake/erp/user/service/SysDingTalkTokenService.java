package com.huake.erp.user.service;

import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.SysDingTalkErrorCode;
import com.huake.erp.user.config.SysDingTalkSdkProperties;
import com.huake.erp.user.vo.resp.SysDingTalkTokenResultDto;
import com.huake.erp.user.entity.SysDingTalkOrg;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.concurrent.TimeUnit;

/**
 * 钉钉企业AccessToken管理服务
 * <p>
 * Redis按企业维度缓存，按官方expireIn提前失效，分布式锁下单飞；
 * 遇到明确的令牌失效错误时清缓存并只重试一次。
 *
 * @author lwk
 * @since 2026-07-22
 */
@Slf4j
@Service
public class SysDingTalkTokenService {

    /** Redis Key前缀：企业AccessToken缓存 */
    private static final String KEY_ORG_TOKEN = "DINGTALK:ORG_TOKEN:";

    /** Redis Key前缀：Token刷新分布式锁 */
    private static final String KEY_LOCK_TOKEN = "DINGTALK:LOCK:TOKEN:";

    @Resource
    private SysDingTalkSdkClient sdkClient;

    @Resource
    private SysDingTalkSdkProperties properties;

    /**
     * 获取企业AccessToken（带Redis缓存 + 分布式锁单飞）
     *
     * @param org 钉钉组织绑定记录
     * @return 有效的企业AccessToken
     */
    public String getOrgAccessToken(SysDingTalkOrg org) {
        Long bindingId = org.getId();
        String cacheKey = KEY_ORG_TOKEN + bindingId;

        // 1. Redis命中直接使用
        String cached = RedisUtil.strGet(cacheKey);
        if (cached != null) {
            return cached;
        }

        // 2. 未命中时获取分布式锁并再次检查
        String lockKey = KEY_LOCK_TOKEN + bindingId;
        boolean locked = RedissonUtil.tryLock(lockKey, 3, 10, TimeUnit.SECONDS);
        if (!locked) {
            // 等锁超时，再查一次缓存（可能其他线程已刷新）
            cached = RedisUtil.strGet(cacheKey);
            if (cached != null) {
                return cached;
            }
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_TOKEN_UNAVAILABLE);
        }

        try {
            // 双重检查
            cached = RedisUtil.strGet(cacheKey);
            if (cached != null) {
                return cached;
            }

            // 3. 调用SDK获取Token
            SysDingTalkTokenResultDto tokenResult = sdkClient.getOrgAccessToken(org.getClientId(), org.getClientSecret());
            String accessToken = tokenResult.getAccessToken();

            // 4. 按expireIn - 安全窗口 - 随机抖动 写缓存
            int ttl = tokenResult.getExpireIn() - properties.getTokenSafetyMargin();
            int jitter = (int) (Math.random() * properties.getTokenJitterMax());
            ttl = Math.max(ttl - jitter, 60);
            RedisUtil.strSet(cacheKey, accessToken, ttl);

            log.info("SysDingTalk org token refreshed, bindingId={}, ttl={}s", bindingId, ttl);
            return accessToken;
        } finally {
            RedissonUtil.unlock(lockKey);
        }
    }

    /**
     * 清除企业AccessToken缓存（解绑、凭证失效时调用）
     *
     * @param bindingId 钉钉组织绑定ID
     */
    public void clearOrgToken(Long bindingId) {
        try {
            RedisUtil.delete(KEY_ORG_TOKEN + bindingId);
            log.info("SysDingTalk org token cache cleared, bindingId={}", bindingId);
        } catch (Exception e) {
            log.warn("Clear org token cache failed, bindingId={}", bindingId, e);
        }
    }
}
