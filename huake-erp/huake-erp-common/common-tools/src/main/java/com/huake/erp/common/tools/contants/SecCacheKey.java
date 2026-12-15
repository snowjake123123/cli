package com.huake.erp.common.tools.contants;

import com.huake.erp.common.tools.util.RedisKeyCacheUtil;

/**
 * 用户登录相关的缓存key
 *
 * @author Liuzy
 * @since 2023-06-30
 */
public final class SecCacheKey {
    private static final String PREFIX = RedisKeyCacheUtil.PREFIX;

    private SecCacheKey() {
    }

    /**
     * token token用户
     */
    public static final String ACCESS_TOKEN = PREFIX + "access_token:";
    public static final String ACCESS_USER = PREFIX + "access_user:";
    public static final String SIMPLE_USER = PREFIX + "simple_user:";

    /**
     * 原始用户token 原始用户
     */
    public static final String ORIGINAL_ACCESS_TOKEN = PREFIX + "original_access_token:";
    public static final String ORIGINAL_ACCESS_USER = PREFIX + "original_access_user:";


    public static final String ACCOUNT_TO_ACCESS_PC = PREFIX + "account_to_access_pc:";
    public static final String ACCOUNT_TO_ACCESS_APP = PREFIX + "account_to_access_app:";

    /**
     * 用户修改后强制提醒退出登录
     */
    public static final String ACCOUNT_LOGOUT_PC = PREFIX + "user_logout_pc:";
    public static final String ACCOUNT_LOGOUT_APP = PREFIX + "user_logout_app:";


    public static final String REFRESH_AUTH = PREFIX + "refresh_auth:";

    /**
     * token续期
     */
    public static final String ACCESS_TOKEN_RENEWAL = PREFIX + "access_token_renewal:";

    public static final String DUPLICATE_LOGIN = PREFIX + "duplicate_login:";

    /**
     * 登录失败计数（账号维度，登录防爆破 P1）
     */
    public static final String LOGIN_FAIL_COUNT = PREFIX + "login_fail_count:";

    /**
     * 登录临时锁定状态（账号维度，键后为规范化用户名）
     */
    public static final String LOGIN_LOCK = PREFIX + "login_lock:";

    /**
     * 登录人机验证码（一次性，键后为 captchaId）
     */
    public static final String LOGIN_CAPTCHA = PREFIX + "login_captcha:";

    /**
     * 组织本位币切换冻结标记（key = 常量 + orgId，value 为批次id；GGXM-2285）。
     * 注意：刻意不带 PREFIX（jh_erp:ten:），保持既有 key 兼容；由冻结服务写入/清除，
     * LoginFilter 封窗与冻结拦截器读取。
     */
    public static final String ORG_BASE_CURRENCY_SWITCH_FROZEN = "org:baseCurrencySwitch:";

    /**
     * 本位币预检冻结锁，后缀为组织 ID；watchdog 续期，进程退出后自动过期。
     */
    public static final String ORG_BASE_CURRENCY_PRECHECK_FROZEN = "org:baseCurrencyPrecheck:";

    /**
     * 本位币切换会话版本，key后缀为tenantId:orgId，解冻后保留以使旧会话持续失效。
     */
    public static final String ORG_BASE_CURRENCY_SESSION_VERSION = "org:baseCurrencySession:";

    /**
     * 本位币失效令牌的退出原因，后缀为令牌，随原会话剩余有效期自动过期。
     */
    public static final String ORG_BASE_CURRENCY_SESSION_REVOKED = "org:baseCurrencySessionRevoked:";

}
