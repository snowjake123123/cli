package com.huake.erp.model.base.annotation;

import com.huake.erp.model.base.enums.FieldTypeEnum;
import com.huake.erp.model.base.enums.PlateNameEnum;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 自定义标记注解
 *
 * @author kimi
 * @since 2022-02-13
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface FieldName {

    /**
     * @return 字段名称
     */
    String value() default "";

    String i18nKey() default "";

    /**
     * @return 数据关联类型
     */
    FieldTypeEnum type() default FieldTypeEnum.STRING;

    /**
     * @return 是否需要校验
     */
    boolean checkFlag() default false;

    /**
     * @return 板块名称
     */
    PlateNameEnum plateName() default PlateNameEnum.BASE;


}
