package com.huake.erp.hr.annotation.attendance;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 考勤操作日志字段值展示元数据，用于将编码持久化为中文名称。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface HrAttLogValue {

    /**
     * 编码映射，格式为 code=name；文案可使用 {0}、{1} 等占位符。
     *
     * @return 编码名称映射
     */
    String[] options() default {};

    /**
     * 敏感值只用于变化判断，日志仅保留脱敏提示。
     */
    boolean masked() default false;

    /**
     * 文案占位符对应的关联字段，按数组下标替换 {0}、{1}。
     *
     * @return 关联字段名
     */
    String[] relatedFields() default {};

    /**
     * 是否为多个编码组成的集合或 JSON 数组。
     *
     * @return 是否集合值
     */
    boolean collection() default false;

    /**
     * 数量的固定单位，仅补在数值后，不影响原始配置比较。
     */
    String unit() default "";

    /**
     * 动态单位的来源字段，优先读当前对象，再读根配置快照。
     */
    String unitField() default "";
}
