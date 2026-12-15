package com.huake.erp.common.config.auth;

import java.util.ArrayList;
import java.util.List;

/**
 * 请求url白名单
 *
 * @author xiaokang
 * @since 2024-04-08
 */
public final class RequestUrlIgnoreConfig {

    public static final List<String> IGNORE_LIST = new ArrayList<>();

    // 注意：后续添加的接口，请使用@IgnoreAuth注解
    // 注意：后续添加的接口，请使用@IgnoreAuth注解
    // 注意：后续添加的接口，请使用@IgnoreAuth注解
    static {
        IGNORE_LIST.add("/login");

        IGNORE_LIST.add("/swagger-resources/**");
        IGNORE_LIST.add("/upload/**");
        IGNORE_LIST.add("/wechat/**");
        IGNORE_LIST.add("/druid/**");
        IGNORE_LIST.add("/actuator/**");
        IGNORE_LIST.add("/instances/**");
        IGNORE_LIST.add("/swagger-ui/**");
        IGNORE_LIST.add("/doc.html");
        IGNORE_LIST.add("/health_check.html");
        IGNORE_LIST.add("/webjars/**");
        IGNORE_LIST.add("/v3/**");
        IGNORE_LIST.add("/favicon.ico");

        IGNORE_LIST.add("/crm/custom/es/**");
        IGNORE_LIST.add("/account/forget/**");
        IGNORE_LIST.add("/user/register/**");
        IGNORE_LIST.add("/user/trial/apply/**");
        // 企微公开回调仅放行已实现的固定入口，避免误把未来新增的/open/wecom接口开放给匿名访问。
        IGNORE_LIST.add("/open/wecom/domain-verification/**");
        // 兼容主服务部署了/api上下文前缀时的内部请求路径。
        IGNORE_LIST.add("/api/open/wecom/domain-verification/**");
        IGNORE_LIST.add("/open/wecom/callback/**");
        IGNORE_LIST.add("/open/wecom/sensitive-info/callback/**");
        IGNORE_LIST.add("/open/wecom/sensitive-info/scan/callback/**");
    }

    private RequestUrlIgnoreConfig() {
    }

}
