package com.huake.erp.common.config;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.cache.Cache;
import org.springframework.data.redis.cache.RedisCache;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.Objects;

/**
 * @author wangkai
 */
public class TtlRedisCacheManager extends RedisCacheManager {

    private static final String TENANT_ABBR = "ten:";

    private static final String SYSTEM_ABBR = "sys";

    public TtlRedisCacheManager(RedisCacheWriter cacheWriter, RedisCacheConfiguration defaultCacheConfiguration) {
        super(cacheWriter, defaultCacheConfiguration);
    }

    @Override
    public Cache getCache(String name) {
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        String newName;
        if (Objects.nonNull(currentUser) && Objects.nonNull(currentUser.getUserId())) {
            newName = TENANT_ABBR + currentUser.getTenantId() + ":" + name;
        } else {
            newName = SYSTEM_ABBR + ":" + name;
        }
        return super.getCache(newName);
    }

    @Override
    protected RedisCache createRedisCache(String name, RedisCacheConfiguration cacheConfig) {
        String[] cells = StringUtils.delimitedListToStringArray(name, "=");
        if (cells.length > 1) {
            name = cells[0];
            String time = cells[1].substring(0, cells[1].length() - 1);
            String unit = cells[1].substring(cells[1].length() - 1);
            long ttl = Long.parseLong(time);
            Duration duration = switch (unit.toLowerCase()) {
                case "s" -> Duration.ofSeconds(ttl);
                case "m" -> Duration.ofMinutes(ttl);
                case "h" -> Duration.ofHours(ttl);
                default -> Duration.ofSeconds(ttl);
            };
            // 根据传参设置缓存失效时间，默认单位是秒
            cacheConfig = cacheConfig.entryTtl(duration);
        }
        return super.createRedisCache(name, cacheConfig);
    }
}
