package com.huake.erp.mail.folder;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.model.base.constants.MailCachePrefix;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.huake.erp.model.base.constants.MailCachePrefix.WATCH_MANAGER_KEY;

/**
 * 邮箱文件夹监听帮助类
 *
 * @author xiaokang
 * @since 2025-08-13
 */
public final class MailFolderHelper {


    public static long getActiveListenerCount() {
        return RedisUtil.hashGetSize(WATCH_MANAGER_KEY);
    }

    /**
     * 获取带区域信息的监听锁
     *
     * @return 是否获取锁成功
     */
    public static boolean getWatchLock() {
        String lockKey = MailCachePrefix.WATCH_LOCK_KEY;
        return RedissonUtil.tryLock(lockKey, 0, -1);
    }

    /**
     * 释放监听锁
     */
    public static void unlock() {
        String lockKey = MailCachePrefix.WATCH_LOCK_KEY;
        RedissonUtil.unlock(lockKey);
    }


    public static Map<String, Set<Long>> getWatchAccountFolders() {
        return RedisUtil.hashGet(WATCH_MANAGER_KEY);
    }

    public static void add(Long accountId, Set<MailFolderInfo> folderInfoList) {
        if (CollUtil.isEmpty(folderInfoList)) {
            return;
        }
        Set<Long> folderSet = folderInfoList.stream().map(MailFolderInfo::getFolderId).collect(Collectors.toSet());
        RedisUtil.hashSet(WATCH_MANAGER_KEY, accountId.toString(), folderSet);
    }

    public static void removeFolder(Long accountId, Set<Long> removeFolderIds) {
        if (CollUtil.isEmpty(removeFolderIds)) {
            return;
        }
        String watchManagerKey = WATCH_MANAGER_KEY;
        Set<Long> folderSet = RedisUtil.hashGet(watchManagerKey, accountId.toString());
        if (CollUtil.isEmpty(folderSet)) {
            return;
        }
        folderSet.removeAll(removeFolderIds);
        if (CollUtil.isNotEmpty(folderSet)) {
            RedisUtil.hashSet(watchManagerKey, accountId.toString(), folderSet);
        } else {
            removeAccount(accountId);
        }
    }

    public static void removeAccount(Long accountId) {
        RedisUtil.hashDelByKeyAndHashKey(WATCH_MANAGER_KEY, String.valueOf(accountId));
    }

    public static void emptyAccountPool() {
        RedisUtil.delete(WATCH_MANAGER_KEY);
    }


}
