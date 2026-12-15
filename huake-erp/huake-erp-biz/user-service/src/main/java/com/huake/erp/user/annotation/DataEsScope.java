package com.huake.erp.user.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 数据权限过滤注解
 *
 * @author xiaokang
 * @since 2023-07-01
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DataEsScope {

    /**
     * 数据权限过滤字段
     */
    String nestTable() default "";

    /**
     * 数据权限过滤字段
     */
    String tableColumn() default "";

    /**
     * builder 数据
     */
    String builderName() default "";

}
