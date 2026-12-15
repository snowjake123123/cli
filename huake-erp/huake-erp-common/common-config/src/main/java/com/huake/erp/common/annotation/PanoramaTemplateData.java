package com.huake.erp.common.annotation;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 全景图权限校验
 *
 * @author heyangyang
 * @since 2025-09-05
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
public @interface PanoramaTemplateData {

    /**
     * 单据类型
     *
     * @see BizSourceBillTypeEnum
     */
    BizSourceBillTypeEnum billType() default BizSourceBillTypeEnum.NONE;

    /**
     * 支持多个单据类型
     */
    BizSourceBillTypeEnum[] billTypes() default {};

}
