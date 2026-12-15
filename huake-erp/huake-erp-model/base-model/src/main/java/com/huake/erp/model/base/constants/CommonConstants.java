package com.huake.erp.model.base.constants;

/**
 * @author xiaokang
 * @since 2022-12-01
 */
public final class CommonConstants {

    public static final int NOT_TRANSLATE_CODE = -99999;

    /**
     * 默认页数
     */
    public static final Integer DEFAULT_PAGE_NUM = 1;

    public static final Integer ZERO = 0;
    public static final Long ZERO_LONG = 0L;

    /**
     * 默认分页大小
     */
    public static final Integer DEFAULT_PAGE_SIZE = 10;


    public static final Long SYSTEM_BY = -1L;

    public static final Long SYSTEM_CREATE_BY = -1L;
    /**
     * 系统制单
     */
    public static final String SYSTEM_PREPARED = "CommonConstants.SYSTEM_PREPARED";
    /**
     * 系统
     */
    public static final String SYSTEM_CREATE_NAME = "CommonConstants.SYSTEM_CREATE_NAME";
    /**
     * 系统名称
     */
    public static final String SYSTEM_NAME = "系统";
    /**
     * 系统创建
     */
    public static final String SYSTEM_CREATOR = "CommonConstants.SYSTEM_CREATOR";
    public static final String SYSTEM_BUILT_IN = "CommonConstants.SYSTEM_BUILT_IN";
    /**
     * 自动生成
     */
    public static final String AUTO_GENERATED = "CommonConstants.AUTO_GENERATED";
    public static final String ALL = "CommonConstants.ALL";
    public static final String PUBLIC_DOCUMENTS = "CommonConstants.PUBLIC_DOCUMENTS";
    public static final String OPENING_BALANCE_IMPORT = "CommonConstants.OPENING_BALANCE_IMPORT";
    /**
     * 已上传
     */
    public static final String UPLOADED = "CommonConstants.UPLOADED";
    public static final String NOT_UPLOADED = "CommonConstants.NOT_UPLOADED";

    /**
     * 漏洞筛选项为空的显示名称
     */
    public static final String EMPTY_NAME = "空";
    public static final String EMPTY = "CommonConstants.EMPTY";
    public static final Long TENANT_CREATE_BY = -2L;
    public static final Long SYSTEM_REDUNDANCY = -999L;
    public static final String MENU_KEY = "MenuKey";
    public static final String CLIENT_TYPE = "Client-Type";
    public static final String SALE_ORDER_CODE_EMPTY = "—";
    public static final String TRACE_ID = "traceId";
    public static final String IDENTIFIER_SLASH = "/";
    // 语言标识名称
    public static final String X_LANGUAGE = "X-Language";
    /**
     * 联系人编码
     */
    public static final String CONTACT_CODE = "LXR%02d";

    /**
     * 公用线程池
     */
    public static final String COMMON_THREAD_POOL_PREFIX = "COMMON_POOL_";

    /**
     * 消息长轮询线程池
     */
    public static final String MESSAGE_THREAD_POOL_PREFIX = "MESSAGE_POOL_";

    /**
     * 邮件线程池
     */
    public static final String MAIL_THREAD_POOL_PREFIX = "MAIL_POOL_";

    /**
     * 邮件线程池
     */
    public static final String MAIL_THREAD_POOL_VERIFY_PREFIX = "MAIL_POOL_VERIFY_";

    /**
     * 邮件虚拟线程池
     */
    public static final String VIR_POOL_MAIL = "VIR_POOL_MAIL_";

    /**
     * 邮件虚拟线程池
     */
    public static final String VIR_POOL_PARSE = "VIR_POOL_PARSE_";

    /**
     * 邮件虚拟线程池
     */
    public static final String VIR_POOL_MAIL_SYNC = "VIR_POOL_SYNC_";

    /**
     * 通用虚拟线程池
     */
    public static final String VIR_THREAD_POOL_PREFIX = "VIR_POOL_";


    /**
     * PDF打印阈值
     */
    public static final int PDF_PAGE_COUNT_MAX = 20;

    /**
     * 24小时转秒 24 * 60 * 60 = 86400
     */
    public static final long ONE_DAY_MILLIONS = 86400;

    /**
     * 漏洞筛选项为空的标识ID
     */
    public static final Long EMPTY_ID = -1L;


    /**
     * 漏洞筛选项为空的标识ID字符串
     */
    public static final String EMPTY_ID_STR = "-1";

    /**
     * 漏洞筛选项为空的显示名称
     */
    public static final String SEPARATOR = "、";

    public static final String STATUS_COLUMN = "CommonConstants.STATUS_COLUMN";

    /**
     * 收到一个图片
     */
    public static final String RECEIVE_A_IMG = "CHAT.RECEIVE.IMG";

    /**
     * 收到一个附件
     */
    public static final String RECEIVE_A_FILE = "CHAT.RECEIVE.FILE";

    private CommonConstants() {
    }

}
