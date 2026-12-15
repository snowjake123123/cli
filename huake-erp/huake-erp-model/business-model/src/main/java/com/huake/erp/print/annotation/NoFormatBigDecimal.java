package com.huake.erp.print.annotation;

/**
 * @author jiangzc
 * @since 2025-06-20
 */

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记该字段在序列化时不进行 BigDecimal 格式化处理
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface NoFormatBigDecimal {
}
