package com.huake.erp.common.tools.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 订单操作前置校验拦截
 *
 * @author xiaokang
 * @since 2026-03-02
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface CancelOrderOperateCheck {
    /**
     * 实体表的类
     *
     * @return {@link Class }<{@link ? }>
     */
    Class<?> objClass() default Object.class;

    /**
     *  获取主键信息 使用SpEL表达式
     *
     * @return long
     */
    String ids() default "";

    /**
     * 单据状态列名(已作废/作废中)
     */
    String statusColumn() default "";
}
