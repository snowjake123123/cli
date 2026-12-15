package com.huake.erp.print.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记需要按行号合并的字段
 * 当相邻行的 lineNum 相同时，标记了此注解的字段对应的列会被合并
 *
 * @author 杨海生
 * @since 2026-01-20
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ExcelMergeByLineNum {

    /**
     * 是否启用合并，默认 true
     */
    boolean enabled() default true;
}
