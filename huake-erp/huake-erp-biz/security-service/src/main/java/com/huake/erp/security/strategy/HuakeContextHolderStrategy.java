package com.huake.erp.security.strategy;

import com.alibaba.ttl.TransmittableThreadLocal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.util.Assert;

/**
 * 针对线程存储安全上下文信息的策略。首选策略由SecurityContextHolder加载。
 *
 * @author xiaokang
 * @since 2023-08-10
 */
public class HuakeContextHolderStrategy implements SecurityContextHolderStrategy {

    private static final TransmittableThreadLocal<SecurityContext> CONTEXT_HOLDER = new TransmittableThreadLocal<>();

    /**
     * Clears the current context.
     */
    @Override

    public void clearContext() {
        CONTEXT_HOLDER.remove();
    }

    /**
     * 获取当前上下文
     *
     * @return 当上线文为空的时候创建一个默认上下文
     */

    @Override
    public SecurityContext getContext() {
        SecurityContext ctx = CONTEXT_HOLDER.get();
        if (ctx == null) {
            ctx = createEmptyContext();
            CONTEXT_HOLDER.set(ctx);
        }
        return ctx;
    }

    /**
     * 设置上下文
     *
     * @param context 上下文的新参数
     */
    @Override
    public void setContext(SecurityContext context) {
        Assert.notNull(context, "Only non-null SecurityContext instances are permitted");
        CONTEXT_HOLDER.set(context);
    }

    /**
     * 创建一个新的空上下文实现，供SecurityContextRepository实现在第一次创建新上下文时使用。
     *
     * @return 空上下文。
     */
    @Override
    public SecurityContext createEmptyContext() {
        return new SecurityContextImpl();
    }

}
