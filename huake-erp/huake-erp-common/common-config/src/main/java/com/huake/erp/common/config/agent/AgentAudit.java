package com.huake.erp.common.config.agent;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * AI Agent 接口审计：所有 /agent/** 接口必须标注
 *
 * <p>操作类型默认 QUERY；写操作由 AgentWriteExecutor 在请求属性中标记 PREVIEW / WRITE / CONFIRM_REJECTED。</p>
 *
 * @author kian
 * @since 2026-10-20
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AgentAudit {

    /**
     * 动作，如 customer.page、customer.create
     *
     * @return 动作
     */
    String action();

    /**
     * 目标类型，如 CUSTOMER、PRODUCT、SUPPLIER、MAIL
     *
     * @return 目标类型
     */
    String targetType() default "";
}
