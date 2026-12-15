package com.huake.erp.user.annotation;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @author alan
 * @since 2024-05-18
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
public @interface UpdateBillTemplateData {
    /**
     * 单据类型
     *
     * @see BizSourceBillTypeEnum
     */
    BizSourceBillTypeEnum billType();

    /**
     * 数据源代码
     */
    int dataCode();
}
