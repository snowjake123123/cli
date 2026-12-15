package com.huake.erp.mail.util;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.model.base.constants.MailCachePrefix;
import com.huake.erp.model.base.constants.NumberConstants;

import java.util.Date;
import java.util.concurrent.TimeUnit;

/**
 * 邮件缓存工具类
 *
 * @author xiaokang
 * @since 2025-08-30
 */
public class MailCacheUtil {


    /**
     * 尝试获取发送邮件锁
     *
     * @param mailId 邮件ID
     * @return true:获取成功 false:获取失败
     */
    public static boolean trySendLock(Long mailId) {
        String sendTaskKey = MailCachePrefix.buildMailSendKey(mailId);
        // 尝试获取锁
        return RedisUtil.tryLock(sendTaskKey, 1, NumberConstants.SIXTY, TimeUnit.SECONDS);
    }


    /**
     * 尝试获取发送邮件锁
     *
     * @param mailId 邮件ID
     */
    public static void releaseSendLock(Long mailId) {
        String sendTaskKey = MailCachePrefix.buildMailSendKey(mailId);
        RedisUtil.unlock(sendTaskKey, 1);
    }


    /**
     * 尝试获取发送任务锁
     *
     * @param tenantId  租户id
     * @param orgId     组织id
     * @param accountId 邮箱账号id
     * @return true:获取成功 false:获取失败
     */
    public static boolean trySendTaskLock(Long tenantId, Long orgId, Long accountId) {
        String sendTaskKey = MailCachePrefix.buildMailSendTaskKey(tenantId, orgId, accountId);
        // 如果锁存在 则续期200秒
        if (existsSendTaskLock(tenantId, orgId, accountId)) {
            RedisUtil.setExpireByKey(sendTaskKey, NumberConstants.TWO_HUNDRED);
            return true;
        }
        // 不存在则尝试获取锁
        return RedisUtil.tryLock(sendTaskKey, 1, NumberConstants.TWO_HUNDRED, TimeUnit.SECONDS);
    }


    /**
     * 判断发送邮件锁是否存在
     *
     * @param tenantId  租户id
     * @param orgId     组织id
     * @param accountId 邮箱账号id
     * @return true:存在 false:不存在
     */
    public static boolean existsSendTaskLock(Long tenantId, Long orgId, Long accountId) {
        String sendTaskKey = MailCachePrefix.buildMailSendTaskKey(tenantId, orgId, accountId);
        return RedisUtil.hasKey(sendTaskKey);
    }

    /**
     * 释放发送任务锁
     *
     * @param tenantId  租户id
     * @param orgId     组织id
     * @param accountId 邮箱账号id
     */
    public static void releaseSendTaskLock(Long tenantId, Long orgId, Long accountId) {
        String sendTaskKey = MailCachePrefix.buildMailSendTaskKey(tenantId, orgId, accountId);
        RedisUtil.unlock(sendTaskKey, 1);
    }

    /**
     * 收信时判断是否要排除发信文件夹
     *
     * @param tenantId  租户id
     * @param orgId     组织id
     * @param accountId 邮箱账号id
     * @return true:排除发送 false:不排除发送
     */
    public static boolean judgeExcludeSendFolder(Long tenantId, Long orgId, Long accountId) {
        return existsSendTaskLock(tenantId, orgId, accountId);
    }


    /**
     * 尝试获取发送任务锁
     *
     * @param tenantId  租户id
     * @param accountId 邮箱账号id
     * @param folderId  文件夹id
     * @return true:获取成功 false:获取失败
     */
    public static boolean tryUpdateFolderSyncTimeLock(Long tenantId, Long accountId, Long folderId) {
        Date now = new Date();
        DateTime endOfDay = DateUtil.endOfDay(DateUtil.date());
        // 1. 先计算总毫秒差
        long totalMs = DateUtil.between(now, endOfDay, DateUnit.SECOND);
        if (totalMs > 0) {
            // 上锁到今天23点59分59秒
            String sendTaskKey = MailCachePrefix.buildMailUpdateFolderSyncTimeKey(tenantId, accountId, folderId);
            return RedisUtil.tryLock(sendTaskKey, 1, totalMs, TimeUnit.SECONDS);
        }
        return false;
    }


    /**
     * 尝试获取发送任务锁 改为3小时 避免频繁更新
     *
     * @param tenantId  租户id
     * @param accountId 邮箱账号id
     * @return true:获取成功 false:获取失败
     */
    public static boolean tryUpdateFolderLock(Long tenantId, Long accountId) {
        String folderKey = MailCachePrefix.buildMailUpdateFolderKey(tenantId, accountId);
        return RedisUtil.tryLock(folderKey, 1, NumberConstants.THREE, TimeUnit.HOURS);
    }

    public static boolean tryInitAccountLock(Long tenantId, Long orgId, Long accountId, long expireSeconds) {
        String initKey = "mail:init:account:" + tenantId + ":" + orgId + ":" + accountId;
        if (RedisUtil.hasKey(initKey)) {
            RedisUtil.setExpireByKey(initKey, expireSeconds);
            return true;
        }
        return RedisUtil.tryLock(initKey, 1, expireSeconds, TimeUnit.SECONDS);
    }

    public static boolean existsInitAccountLock(Long tenantId, Long orgId, Long accountId) {
        String initKey = "mail:init:account:" + tenantId + ":" + orgId + ":" + accountId;
        return RedisUtil.hasKey(initKey);
    }

    public static void releaseInitAccountLock(Long tenantId, Long orgId, Long accountId) {
        String initKey = "mail:init:account:" + tenantId + ":" + orgId + ":" + accountId;
        RedisUtil.unlock(initKey, 1);
    }
}
