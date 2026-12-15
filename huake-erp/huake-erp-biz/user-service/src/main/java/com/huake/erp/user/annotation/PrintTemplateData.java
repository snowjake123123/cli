package com.huake.erp.user.annotation;

import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @author wangkai
 * @since 2023-08-08
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
public @interface PrintTemplateData {
    /**
     * 单据类型
     *
     * @see SysRuleBillCodeEnum
     */
    SysRuleBillCodeEnum billType();

    /**
     * 数据源代码
     */
    String dataCode();
}
