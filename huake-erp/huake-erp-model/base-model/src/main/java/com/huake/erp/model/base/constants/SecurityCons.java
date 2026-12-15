package com.huake.erp.model.base.constants;

import cn.hutool.extra.servlet.ServletUtil;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

/**
 * 安全认证
 *
 * @author Liuzy
 * @since 2023-02-07
 */
public final class SecurityCons {
    /** Bearer 令牌前缀 */
    public static final String TOKEN_PREFIX = "Bearer ";
    /** 标准访问凭证请求头 */
    public static final String AUTHORIZATION = "Authorization";
    /**
     * 兼容旧 Feign 调用的无在线凭证值，保留接口入参，不再发送失效的硬编码令牌。
     * 后台调用仍须携带 Feign-Request 和 SecurityCurrentUser，由主服务恢复业务身份。
     *
     * @deprecated 有真实会话时应传入实际访问凭证；无会话时此空值不代表有效令牌。
     */
    @Deprecated
    public static final String AUTHORIZATION_VALUE = "";
    /** 服务间 Feign 调用标识头 */
    public static final String FEIGN_REQUEST = "Feign-Request";
    /** 服务间 Feign 调用标识头取值 */
    public static final String FEIGN_REQUEST_VALUE = "true";

    /**
     * 登录用户信息
     */
    public static final String SECURITY_CURRENT_USER = "SecurityCurrentUser";
    /**
     * 内部服务凭证头；后台任务（如 Saga 恢复）无自然人在线凭证时的服务身份降级，
     * 该头对 ERP 服务是惰性的，由 WMS 令牌校验器消费并按 SecurityCurrentUser 头建立业务身份
     */
    public static final String INTERNAL_SERVICE_AUTH = "X-Internal-Auth";
    /**
     * 内置内部服务凭证，与 WMS 侧 WmsOpaqueTokenIntrospector 内置常量保持一致，无需配置即可用
     */
    public static final String INTERNAL_SERVICE_TOKEN = "3f9a7c2e5b1d4806a8e4f2c7d5b09361";
    /**
     * 登录页面
     */
    public static final AntPathRequestMatcher DEFAULT_ANT_PATH_REQUEST_MATCHER =
            new AntPathRequestMatcher("/login", ServletUtil.METHOD_POST);
    public static final AntPathRequestMatcher SWITCH_USER_REQUEST_MATCHER =
            new AntPathRequestMatcher("/switch", ServletUtil.METHOD_POST);
    public static final AntPathRequestMatcher MESSAGE_POLLING_REQUEST_MATCHER =
            new AntPathRequestMatcher("/message/polling", ServletUtil.METHOD_POST);


    private SecurityCons() {
    }
}
