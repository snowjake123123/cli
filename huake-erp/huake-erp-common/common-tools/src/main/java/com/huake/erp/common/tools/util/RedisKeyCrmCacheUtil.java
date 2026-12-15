package com.huake.erp.common.tools.util;

import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.toolkit.StringPool;

/**
 * 客户redis缓存设置
 *
 * @author heyangyang
 * @since 2024-03-08
 */
public final class RedisKeyCrmCacheUtil {

    private RedisKeyCrmCacheUtil() {

    }

    private static final String CRM_PREFIX = "crm:";

    /**
     * 获取redis私海+冲突查询redis key
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     * @return 符合缓存的数据
     */
    public static String getOrgRedisCache(Long tenantId, Long orgId) {
        StringBuilder builder = new StringBuilder(RedisKeyCacheUtil.PREFIX);
        builder.append(tenantId)
                .append(StrPool.COLON)
                .append(CRM_PREFIX)
                .append(StringPool.ASTERISK)
                .append(StrPool.COLON)
                .append(RedisKeyCacheUtil.ORG_PREFIX)
                .append(orgId);
        return builder.toString();
    }

    /**
     * 删除客户缓存数据所有信息
     *
     * @return 需要删除的客户所有缓存数据
     */
    public static String getAll() {
        StringBuilder builder = new StringBuilder(RedisKeyCacheUtil.PREFIX);
        builder.append("*")
                .append(CRM_PREFIX)
                .append("*");
        return builder.toString();
    }

}
