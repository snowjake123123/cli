package com.huake.erp.user.util;

import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.model.base.enums.ClientTypeEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;

import java.util.Set;

import static com.huake.erp.model.base.enums.RedisDataKeyEnum.getRealKey;

/**
 * 在线用户工具类
 *
 * @author xiaokang
 * @since 2025-09-29
 */
public class OnlineUserUtil {

    private static final RedisDataKeyEnum ONLINE_USERS = RedisDataKeyEnum.ONLINE_USERS;

    /**
     * 设置在线用户
     *
     * @param tenantId  租户ID
     * @param accountId 账号ID
     */
    public static boolean exists(Long tenantId, Long accountId) {
        return RedisUtil.hasKey(getRealKey(ONLINE_USERS, tenantId, accountId));
    }

    /**
     * 设置在线用户
     *
     * @param tenantId  租户ID
     * @param accountId 账号ID
     * @param userId    用户ID
     */
    public static void set(Long tenantId, Long accountId, Long userId, ClientTypeEnum clientType) {
        String realKey = getRealKey(ONLINE_USERS, tenantId, accountId);
        // 存储用户ID和客户端类型
        RedisUtil.hashSet(realKey, clientType.name(), userId, ONLINE_USERS.getExpire());
    }

    /**
     * 删除在线用户
     *
     * @param tenantId  租户ID
     * @param accountId 账号ID
     */
    public static void delete(Long tenantId, Long accountId, ClientTypeEnum clientType) {
        RedisUtil.hashDelByKeyAndHashKey(getRealKey(ONLINE_USERS, tenantId, accountId), clientType.name());
    }


    /**
     * 获取在线用户数
     *
     * @param tenantId       租户ID
     * @param redisScanCount redis扫描数量
     * @return 在线用户数
     */
    public static long getOnlineCount(Long tenantId, Long redisScanCount) {
        Set<String> keys = RedisUtil.getScanKeys(getRealKey(ONLINE_USERS, tenantId), RedisUtil.LikeType.ONLINE_DEFINED, redisScanCount);
        return keys.size();
    }
}
