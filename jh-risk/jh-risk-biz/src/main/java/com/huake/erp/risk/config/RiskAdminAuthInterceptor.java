package com.huake.erp.risk.config;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Objects;

/**
 * 风控管理接口鉴权拦截器
 * <p>jh-risk 为独立微服务，管理接口(/system/risk/**)仅依赖网关注入的 X-Token；
 * 网关只做 Bearer 格式校验，若本服务无法从 token 解析出用户(坏 token/已过期)，
 * 此前会 fail-open 放行，导致未认证者可读写风控配置。
 * 此拦截器强制校验用户上下文，解析失败直接 401，杜绝鉴权缺口。
 * 注：/risk/check、/risk/preview 为网关内部调用路径(不带 /system 前缀)，不受影响。</p>
 *
 * @author workbuddy
 * @since 2026-08-10
 */
@Slf4j
@Component
public class RiskAdminAuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        SimpleUserInfo user = null;
        try {
            user = SecurityUtil.getSimpleUser();
        } catch (Exception e) {
            log.warn("风控管理接口解析用户失败 uri={}", request.getRequestURI());
        }
        if (Objects.isNull(user) || Objects.isNull(user.getUserId())) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"success\":false,\"message\":\"认证失败或登录已过期，请重新登录\"}");
            return false;
        }
        return true;
    }
}