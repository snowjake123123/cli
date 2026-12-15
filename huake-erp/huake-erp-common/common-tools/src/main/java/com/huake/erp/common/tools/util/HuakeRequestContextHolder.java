package com.huake.erp.common.tools.util;

import com.alibaba.ttl.TransmittableThreadLocal;

import javax.servlet.http.HttpServletRequest;

/**
 * TransmittableThreadLocal
 *
 * @author xiaokang
 * @since 2023-09-14
 */
public final class HuakeRequestContextHolder {

    private static final TransmittableThreadLocal<HttpServletRequest> CONTEXT_HOLDER = new TransmittableThreadLocal<>();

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
    public static HttpServletRequest getContext() {
        HttpServletRequest ctx = CONTEXT_HOLDER.get();
        CONTEXT_HOLDER.set(ctx);
        return ctx;
    }

    /**
     * 设置上下文
     *
     * @param request 上下文的新参数
     */
    public static void setContext(HttpServletRequest request) {
        CONTEXT_HOLDER.set(request);
    }


}

