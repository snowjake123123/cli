package com.huake.erp.common.tools.util;

import com.alibaba.ttl.TransmittableThreadLocal;
import com.huake.erp.security.model.SimpleUserInfo;

/**
 * 简单用户的上下文holder
 *
 * @author 杨海生
 * @since 2026年1月4日
 */
public final class SimpleUserContextHolder {

    private static final TransmittableThreadLocal<SimpleUserInfo> CONTEXT_HOLDER = new TransmittableThreadLocal<>();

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
    public static SimpleUserInfo getContext() {
        SimpleUserInfo ctx = CONTEXT_HOLDER.get();
        CONTEXT_HOLDER.set(ctx);
        return ctx;
    }

    /**
     * 设置上下文
     *
     * @param userInfo 上下文的新参数
     */
    public static void setContext(SimpleUserInfo userInfo) {
        CONTEXT_HOLDER.set(userInfo);
    }

}

