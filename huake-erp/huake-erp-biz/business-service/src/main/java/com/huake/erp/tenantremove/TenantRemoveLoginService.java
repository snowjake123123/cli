package com.huake.erp.tenantremove;

import com.alibaba.fastjson2.JSONPath;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.tenantremove.core.TenantRemoveEngine;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.StringCodec;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 按会话中的真实租户撤销登录，不按共享账号踢出其他租户的身份。
 *
 * @author sunxk
 * @since 2026-11-06
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "tenant.remove.enabled", havingValue = "true")
public class TenantRemoveLoginService {

    /**
     * 沿用认证缓存所在 Redis，迭代扫描兼容单机与集群，不使用 KEYS 或缓存全部键。
     */
    private final RedissonClient redisson;
    /**
     * 历史缓存缺少租户字段时，以当前 ERP 用户主键核实归属，包含逻辑删除用户。
     */
    private final JdbcTemplate jdbc;

    /**
     * 共用项目现有 Redis 客户端及登录缓存序列化方式。
     */
    public TenantRemoveLoginService(RedissonClient redisson, JdbcTemplate jdbc) {
        this.redisson = redisson;
        this.jdbc = jdbc;
    }

    /**
     * 调用前必须已提交租户禁用；Redis 异常直接抛出，调用方不得生成完成屏障。
     */
    public void revoke(Long tenantId) {
        if (!JHLongUtil.isNotNullOrZero(tenantId) || tenantId <= 1) {
            throw new IllegalArgumentException("租户 ID 无效，默认租户不允许撤销登录");
        }
        try {
            revokeSessions(tenantId);
        } catch (RuntimeException exception) {
            log.error("撤销租户登录会话失败，tenantId={}", tenantId, exception);
            throw new IllegalStateException("撤销租户登录会话失败，请查看服务日志中的具体原因后继续原清理任务", exception);
        }
    }

    /**
     * 清理业务缓存及 API 会话，租户登录禁用标记位于独立命名空间。
     */
    public void cleanup(Long tenantId) {
        revoke(tenantId);
        redisson.getKeys().deleteByPattern(tenantId + ":*");
        // Manager 与 ERP 共用租户 Redis 时，管理平台的编辑暂存键按目标 ID 精确删除。
        redisson.getKeys().delete(RedisDataKeyEnum.getRealKey(RedisDataKeyEnum.TENANT_CAPACITY_IS_OVER, tenantId),
                "edit:tenant:" + tenantId);
        for (String prefix : List.of(AgentCons.CACHE_TOKEN, AgentCons.CACHE_USER)) {
            for (String key : redisson.getKeys().getKeysByPattern(prefix + "*", 500)) {
                String value = redisson.<String>getBucket(key, StringCodec.INSTANCE).get();
                if (value != null && tenantId.equals(sessionTenantId(value))) {
                    redisson.getKeys().delete(key);
                }
            }
        }
    }

    /**
     * 只移除当前身份属于目标租户的会话，保留同账号在其他租户的会话。
     */
    private void revokeSessions(Long tenantId) {
        // 禁用已提交后才设置；不随会话过期，防止在途旧请求把认证缓存重新写回。
        RedisUtil.strSet(TenantRemoveEngine.LOGIN_BLOCK_PREFIX + tenantId, Boolean.TRUE);
        int unmatched = 0;
        // 用户到 Token 的索引只记录最后一次登录，不能覆盖历史多端及检查登录会话。
        for (String prefix : List.of(SecCacheKey.ACCESS_USER, SecCacheKey.SIMPLE_USER)) {
            for (String key : redisson.getKeys().getKeysByPattern(prefix + "*", 500)) {
                // 旧缓存携带已不存在的 Java 类名，只读取原始 JSON，不能反序列化成用户实体。
                String value = redisson.<String>getBucket(key, StringCodec.INSTANCE).get();
                if (value == null) {
                    continue;
                }
                Long owner = sessionTenantId(value);
                if (!JHLongUtil.isNotNullOrZero(owner)) {
                    // 共享 Redis 中已无法匹配当前用户的旧会话不属于本次可确认范围，保留而不全局阻断。
                    unmatched++;
                    continue;
                }
                if (tenantId.equals(owner)) {
                    String token = key.substring(prefix.length());
                    if (!RedisUtil.strDelByKeys(List.of(SecCacheKey.ACCESS_USER + token, SecCacheKey.SIMPLE_USER + token,
                            SecCacheKey.ORIGINAL_ACCESS_TOKEN + token, SecCacheKey.ACCESS_TOKEN_RENEWAL + token))) {
                        throw new IllegalStateException("删除租户登录缓存失败，未确认会话撤销完成");
                    }
                }
            }
        }
        // 在线统计属于租户范围，账号可能跨租户共享，不能删除全账号登录状态。
        String onlinePrefix = RedisDataKeyEnum.getRealKey(RedisDataKeyEnum.ONLINE_USERS, tenantId) + ":";
        for (String key : redisson.getKeys().getKeysByPattern(onlinePrefix + "*", 500)) {
            RedisUtil.strDelByKey(key);
        }
        log.info("租户登录撤销完成，tenantId={}，未匹配当前用户的历史缓存条目数={}，这些条目保持原样", tenantId, unmatched);
    }

    /**
     * 优先使用根级租户；缺少时查当前用户归属，不使用共享账号或嵌套 originalUser 推测租户。
     */
    private Long sessionTenantId(String json) {
        String root = json.stripLeading().startsWith("[") ? "$[1]" : "$";
        Object value = JSONPath.extract(json, root + ".tenantId");
        if (value != null) {
            return positiveId(value);
        }
        Long userId = positiveId(JSONPath.extract(json, root + ".userId"));
        if (!JHLongUtil.isNotNullOrZero(userId)) {
            return null;
        }
        List<Long> tenants = jdbc.queryForList("SELECT tenant_id FROM sys_user WHERE user_id=?", Long.class, userId);
        return tenants.isEmpty() ? null : tenants.get(0);
    }

    /**
     * 缺失或无效身份不能作为删除依据；不将小数或超长 ID 截断为另一个用户。
     */
    private Long positiveId(Object value) {
        if (value == null || !String.valueOf(value).matches("[1-9][0-9]{0,18}")) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(value));
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
