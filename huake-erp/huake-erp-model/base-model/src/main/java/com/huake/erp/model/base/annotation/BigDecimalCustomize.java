package com.huake.erp.model.base.annotation;


import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.huake.erp.model.base.serializer.BigDecimalSerializer;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;


/**
 * json序列化小数点精确位数注解
 *
 * @author xiaokang
 * @since 2024-03-07
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@JsonSerialize(using = BigDecimalSerializer.class)
public @interface BigDecimalCustomize {

    /**
     * 精确位数 默认2位
     */
    int scale() default 7;

}
