package com.huake.erp.model.base.constants;


/**
 * 公共缓存前缀
 *
 * @author liuzhouyang
 * @since 2023-01-08
 */
public final class CommonCachePrefix {
    private CommonCachePrefix() {
    }

    /**
     * 缓存key分隔符
     */
    public static final String SEPARATOR = ":";

    public static final String ROLE_PREFIX_SUB = "ROLE_";

    public static final String EXCHANGE_RATE = "common:exchange_rate:{}";


    public static final String IMPORT_LOCK = "%s:common_import:%s:%s";
    public static final String CODE_LOCK = "code_rule:%s:%s";

    /**
     * 记录错误打印模板附件处理key
     */
    public static final String PRINT_ERROR_FILE_CODE = "%s:print:error_file:%s:user:%s";

    public static final String RATE_SYNC_LOCK = "common:sync_rate_lock";

    public static final String CRM_CHECK_CONFLICT = "%s:check_conflict:%s:user:%s";

    /** UMail活动统计更新时间 {tenantId}:edm:umail:campaign:stat_refresh:{orgId} */
    public static final String UMAIL_CAMPAIGN_STAT_REFRESH = "%s:edm:umail:campaign:stat_refresh:%s";
}
