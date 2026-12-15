package com.huake.erp.model.base.constants;

/**
 * 邮箱相关 Redis 键；邮件服务仍使用本类，需保持已有键格式以兼容在线缓存。
 *
 * @author xiaokang
 * @since 2023-02-15
 */
public final class MailCachePrefix {


    private MailCachePrefix() {
    }

    /**
     * 说明：邮箱账号
     * 示例：{tenantId}:ma:{orgId}:{userId}
     * 存储结构：hash
     * 内容：<{accountId},{MailAccountVo}>
     */
    public static final String MAIL_ACCOUNT = "%s:ma:%s:%s";

    /**
     * 说明：邮箱同步进度条缓存
     * 示例：{tenantId}:msp:{userId}
     * 存储结构：string
     * 内容：process
     */
    public static final String MAIL_SYNC_PROCESS = "%s:msp:%s:%s";

    /**
     * 说明 邮箱文件夹 同步时间
     * 示例：{tenantId}:mail_folder:{accountId}:{folderId}
     * 存储结构：string
     * 内容：process
     */
    public static final String MAIL_FOLDER_UPDATE_SYNC_TIME = "%s:mail_folder_sync:%s:%s";

    /**
     * 说明 邮箱文件夹更新锁
     * 示例：{tenantId}:mail_folder:{accountId}
     * 存储结构：string
     * 内容：process
     */
    public static final String MAIL_FOLDER_UPDATE = "%s:mail_folder:%s";

    /**
     * 说明：邮箱发送锁
     * 示例：{tenantId}:mst:{userId}
     * 存储结构：string
     * 内容：process
     */
    public static final String MAIL_SEND_TASK = "%s:mst:%s:%s";

    /**
     * 说明：邮箱发送锁
     * 示例：mail:send:{mailId}
     * 存储结构：string
     * 内容：process
     */
    public static final String MAIL_SEND = "mail:send:%s";

    /**
     * 说明：邮箱同步进度key
     */
    public static final String MAIL_SYNC_PREFIX = "mhss";

    /**
     * 说明：邮箱同步进度条缓存
     * 示例：{tenantId}:mhss:{userId}
     * 存储结构：string
     * 内容：<true or false>
     */
    public static final String MAIL_HIS_SYNC_STATUS = "%s:mhss:%s:%s:%s";

    /**
     * 说明：邮箱账号 uid zSet
     * 示例：{tenantId}:account_uid:{orgId}:{accountId}:{folderId}
     * 存储结构：zSet
     * 内容：uid
     */
    public static final String MAIL_ACCOUNT_UNIQUE_KEY = "%s:account_uid:%s:%s:%s";

    /**
     * 说明：邮箱监听锁
     * 示例：watch:lock
     * 存储结构：string
     * 内容：1
     */
    public static final String WATCH_LOCK_KEY = "common:watch:lock";

    /** 邮箱监听管理器的共享缓存键。 */
    public static final String WATCH_MANAGER_KEY = "common:watch:manager";

    /**
     * 说明：邮件同步批次计数
     * 示例：mail_sync:{accountId}:{folderId}:{batchId}:count
     * 存储结构：String
     * 内容：批次计数
     */
    public static final String MAIL_SYNC_BATCH_COUNT = "mail_sync:%s:%s:%s:count";

    /**
     * 说明：邮件同步最大UID
     * 示例：mail_sync:{accountId}:{folderId}:{batchId}:max_uid
     * 存储结构：String
     * 内容：最大UID
     */
    public static final String MAIL_SYNC_BATCH_MAX_UID = "mail_sync:%s:%s:%s:max_uid";

    /**
     * 说明：邮件同步消息状态
     * 示例：mail_sync:{accountId}:{folderId}:{batchId}:{startUid}_{endUid}
     * 存储结构：String
     * 内容：处理状态码（0-未处理，1-处理中，2-已完成）
     */
    public static final String MAIL_SYNC_MESSAGE_STATUS = "mail_sync:%s:%s:%s:%s_%s";

    /**
     * 说明：邮件读信追踪防重缓存
     * 示例：mail:trace:read:{id}
     * 存储结构：String
     * 内容：1（标记已处理）
     */
    public static final String MAIL_READ_TRACE = "mail:trace:read:%s";

    /**
     * 组装邮箱文件夹的邮件唯一标识集合键。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @param accountId 邮箱账号 ID
     * @param folderId 文件夹 ID
     * @return 文件夹唯一标识集合键
     */
    public static String buildMailAccountKey(Long tenantId, Long orgId, Long accountId, Long folderId) {
        return String.format(MAIL_ACCOUNT_UNIQUE_KEY, tenantId, orgId, accountId, folderId);
    }

    /**
     * 组装邮箱账号key
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     * @return MAIL_ACCOUNT
     */
    public static String buildMailAccountKey(Long tenantId, Long orgId, Long userId) {
        return String.format(MAIL_ACCOUNT, tenantId, orgId, userId);
    }

    /**
     * 组装用户邮箱账号历史邮件同步key
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     * @return MAIL_ACCOUNT
     */
    public static String buildMailHisSyncStatusKey(Long tenantId, Long orgId, Long userId, Long accountId) {
        return String.format(MAIL_HIS_SYNC_STATUS, tenantId, orgId, userId, accountId);
    }

    /**
     * 邮箱同步进度条缓存key
     *
     * @param tenantId 租户id
     * @param userId   当前登录token
     * @return 邮箱同步进度条
     */
    public static String buildMailSyncProcessKey(Long tenantId, Long orgId, Long userId) {
        return String.format(MAIL_SYNC_PROCESS, tenantId, orgId, userId);
    }

    /**
     * 邮箱发送锁缓存key
     *
     * @param tenantId  租户id
     * @param orgId     组织ID
     * @param accountId 邮箱账号id
     * @return 邮箱发送锁缓存key
     */
    public static String buildMailSendTaskKey(Long tenantId, Long orgId, Long accountId) {
        return String.format(MAIL_SEND_TASK, tenantId, orgId, accountId);
    }

    /**
     * 邮箱发送锁缓存key
     *
     * @param mailId 邮件id
     * @return 邮箱发送锁缓存key
     */
    public static String buildMailSendKey(Long mailId) {
        return String.format(MAIL_SEND, mailId);
    }

    /**
     * 邮箱文件夹更新时间锁缓存key
     *
     * @param tenantId  租户id
     * @param accountId 邮箱账号id
     * @param folderId  文件夹id
     * @return 邮箱文件夹更新时间锁缓存key
     */
    public static String buildMailUpdateFolderSyncTimeKey(Long tenantId, Long accountId, Long folderId) {
        return String.format(MAIL_FOLDER_UPDATE_SYNC_TIME, tenantId, accountId, folderId);
    }

    /**
     * 邮箱文件夹更新锁缓存key
     *
     * @param tenantId  租户id
     * @param accountId 邮箱账号id
     * @return 邮箱文件夹更新锁缓存key
     */
    public static String buildMailUpdateFolderKey(Long tenantId, Long accountId) {
        return String.format(MAIL_FOLDER_UPDATE, tenantId, accountId);
    }

    /**
     * 构建邮件同步批次计数key
     *
     * @param accountId 账户id
     * @param folderId  文件夹id
     * @param batchId   批量id
     */
    public static String buildMailSyncBatchCountKey(long accountId, long folderId, long batchId) {
        return String.format(MAIL_SYNC_BATCH_COUNT, accountId, folderId, batchId);
    }

    /**
     * 构建邮件同步最大UID key
     *
     * @param accountId 账户id
     * @param folderId  文件夹id
     * @param batchId   批量id
     */
    public static String buildMailSyncBatchMaxUidKey(long accountId, long folderId, long batchId) {
        return String.format(MAIL_SYNC_BATCH_MAX_UID, accountId, folderId, batchId);
    }

    /**
     * 构建邮件同步消息状态key
     *
     * @param accountId 账户id
     * @param folderId  文件夹id
     * @param batchId   批量id
     * @param startUid  开始UID
     * @param endUid    结束UID
     */
    public static String buildMailSyncMessageStatusKey(long accountId, long folderId, long batchId, long startUid, long endUid) {
        return String.format(MAIL_SYNC_MESSAGE_STATUS, accountId, folderId, batchId, startUid, endUid);
    }

    /**
     * 构建邮件读信追踪防重key
     *
     * @param id 读信记录ID
     * @return 邮件读信追踪key
     */
    public static String buildMailReadTraceKey(Long id) {
        return String.format(MAIL_READ_TRACE, id);
    }
}
