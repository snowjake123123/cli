package com.huake.erp.common.tools.util;

import com.alibaba.ttl.TransmittableThreadLocal;

/**
 * 打印上下文 TransmittableThreadLocal 持有器
 * <p>
 * 全局唯一 Holder，通过 {@link PrintContext} 持有所有打印附加参数，
 * 支持线程池场景下的上下文传递（与 {@link PrintQuotationContextHolder} 保持一致的写法）。
 * </p>
 *
 * @author 杨海生
 * @since 2026-03-03
 */
public final class PrintContextHolder {

    private static final TransmittableThreadLocal<PrintContext> CONTEXT_HOLDER =
            new TransmittableThreadLocal<>();

    private PrintContextHolder() {
    }

    /**
     * 设置打印上下文
     *
     * @param context 打印上下文
     */
    public static void setContext(PrintContext context) {
        CONTEXT_HOLDER.set(context);
    }

    /**
     * 获取打印上下文，可能为 null
     *
     * @return 打印上下文
     */
    public static PrintContext getContext() {
        return CONTEXT_HOLDER.get();
    }

    /**
     * 清除上下文（必须在 finally 中调用，防止内存泄漏）
     */
    public static void clearContext() {
        CONTEXT_HOLDER.remove();
    }
}
