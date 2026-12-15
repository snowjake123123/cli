package com.huake.erp.print.schema;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 键由数据决定的字段（Map&lt;String, String&gt;）：例如自定义表单每个表单的字段都不一样，按「字段名 → 值」给出。
 * 字典里放在 maps（不逐个列出键）；设计器按所选预览单据列出它有的键，模板里写「路径.键」，打印时按键取值、没有时为空。
 * 键里不能有「.」（路径分隔符），取数时替换掉。
 *
 * @author kian
 * @since 2026-11-09
 */
@Target(ElementType.RECORD_COMPONENT)
@Retention(RetentionPolicy.RUNTIME)
public @interface PrintMap {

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
     * 字段栏里没有预览单据时的提示
     *
     * @return 提示
     */
    String hint() default "";
}
