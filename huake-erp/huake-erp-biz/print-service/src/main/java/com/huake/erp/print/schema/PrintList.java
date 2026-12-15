package com.huake.erp.print.schema;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 列表：组件是 List&lt;record&gt;，表格可以选它做数据源；列表里的字段用相对路径
 *
 * @author kian
 * @since 2026-11-02
 */
@Target({ElementType.RECORD_COMPONENT, ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface PrintList {

    /**
     * 中文名
     *
     * @return 中文名
     */
    String name();

    /**
     * 英文名
     *
     * @return 英文名
     */
    String nameEn();

    /**
     * 标签可以按这个列表每条记录出一张
     *
     * @return 是否作为标签记录来源
     */
    boolean labelSource() default false;
}
