package com.huake.erp.common.config.agent;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * AI Agent 接口功能权限
 *
 * <p>仅允许已通过 Agent 令牌认证的请求访问；当前用户拥有 {@link #anyOf()} 中任一菜单/按钮权限码即放行。
 * {@link #menu()} 指定数据权限所依据的 ERP 页面权限码，切面会把该页面的 menuId 写入 MenuKey 请求头，
 * 使 @DataScope 等数据权限组件与用户在 ERP 对应页面上的数据范围一致。</p>
 *
 * @author kian
 * @since 2026-10-20
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AgentPermission {

    /**
     * 任一满足即可的权限码；为空表示只要求已认证
     *
     * @return 权限码
     */
    String[] anyOf() default {};

    /**
     * 数据权限依据的页面权限码；为空时取 anyOf 中当前用户拥有的第一个
     *
     * @return 页面权限码
     */
    String[] menu() default {};
}
