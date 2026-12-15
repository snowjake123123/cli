package com.huake.erp.common.tools.util;

import com.alibaba.ttl.TransmittableThreadLocal;
import com.huake.erp.security.model.SecurityUserInfo;

import javax.servlet.http.HttpServletRequest;

/**
 * TransmittableThreadLocal
 *
 * @author xiaokang
 * @since 2023-09-14
 */
public final class HuakeSecurityContextHolder {

    private static final TransmittableThreadLocal<SecurityUserInfo> CONTEXT_HOLDER = new TransmittableThreadLocal<>();

    private static final TransmittableThreadLocal<HttpServletRequest> CONTEXT_REQUEST_HOLDER = new TransmittableThreadLocal<>();

    /**
     * Clears the current context.
     */
    public static void clearContext() {
        CONTEXT_HOLDER.remove();
    }

    /**
     * 获取当前上下文
     *
     * @return 当上线文为空的时候创建一个默认上下文
     */
    public static SecurityUserInfo getContext() {
        SecurityUserInfo ctx = CONTEXT_HOLDER.get();
        CONTEXT_HOLDER.set(ctx);
        return ctx;
    }

    /**
     * 设置上下文
     *
     * @param userInfo 上下文的新参数
     */
    public static void setContext(SecurityUserInfo userInfo) {
        CONTEXT_HOLDER.set(userInfo);
    }

    /**
     * Clears the current context.
     */
    public static void clearRequestContext() {
        CONTEXT_REQUEST_HOLDER.remove();
    }

    /**
     * 获取当前上下文
     *
     * @return 当上线文为空的时候创建一个默认上下文
     */
    public static HttpServletRequest getRequestContext() {
        HttpServletRequest ctx = CONTEXT_REQUEST_HOLDER.get();
        CONTEXT_REQUEST_HOLDER.set(ctx);
        return ctx;
    }

    /**
     * 设置上下文
     *
     * @param request 上下文的新参数
     */
    public static void setRequestContext(HttpServletRequest request) {
        CONTEXT_REQUEST_HOLDER.set(request);
    }


}

