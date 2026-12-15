package com.huake.erp.common.tools.annotation;

import com.huake.erp.model.base.enums.CrmOperateEsTypeEnum;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @author lwk
 * @date 2024/12/09
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface CrmWriteEs {
    /**
     * @return 操作类型
     */
    CrmOperateEsTypeEnum operateType() default CrmOperateEsTypeEnum.EDIT;

    /**
     * 获取客户id的属性索引，默认为0
     *
     * @return int
     */
    int fieldIndex() default 0;

    /**
     * 获取客户id的属性名，默认为customerId
     *
     * @return {@link String }
     */
    String fieldName() default "customerId";

    /**
     * 客户id类型
     *
     * @return {@link Class }<{@link ? }>
     */
    Class<?> fieldType() default String.class;

    /**
     * 获取客户id的实体类，（在参数对象的对象中包含customerId属性）如果未配置，则默认在参数对象中的外层获取id
     *
     * @return {@link Class }<{@link ? }>
     */
    Class<?> fieldClass() default Object.class;
}
