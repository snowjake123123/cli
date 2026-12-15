package com.huake.erp.common.context;

import com.alibaba.ttl.TransmittableThreadLocal;

/**
 * 租户忽略上下文
 * 用于在当前线程中标记是否忽略租户过滤
 *
 * @author 杨海生
 * @since 2026-01-28
 */
public class TenantIgnoreContext {

    private static final TransmittableThreadLocal<Boolean> CONTEXT_HOLDER = new TransmittableThreadLocal<>();


    /**
     * 设置是否忽略租户
     *
     * @param ignore true: 忽略; false: 不忽略
     */
    public static void setIgnore(boolean ignore) {
        CONTEXT_HOLDER.set(ignore);
    }

    /**
     * 获取是否忽略租户
     *
     * @return true: 忽略; false: 不忽略
     */
    public static boolean isIgnored() {
        Boolean ignore = CONTEXT_HOLDER.get();
        // 仿照HuakeSecurityContextHolder的写法，虽然对Boolean类型意义不大，但保持一致
        CONTEXT_HOLDER.set(ignore);
        return Boolean.TRUE.equals(ignore);
    }

    /**
     * 清除上下文
     */
    public static void clear() {
        CONTEXT_HOLDER.remove();
    }
}
