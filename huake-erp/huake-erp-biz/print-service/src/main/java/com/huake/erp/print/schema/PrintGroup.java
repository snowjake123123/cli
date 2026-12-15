package com.huake.erp.print.schema;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 字段分组：组件是一个 record，里面的字段在设计器里归为一组，路径为 上级.组件名.字段名
 *
 * @author kian
 * @since 2026-11-02
 */
@Target({ElementType.RECORD_COMPONENT, ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface PrintGroup {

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
}
