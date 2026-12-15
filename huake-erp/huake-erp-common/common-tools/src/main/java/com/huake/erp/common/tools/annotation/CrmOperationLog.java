package com.huake.erp.common.tools.annotation;

import com.huake.erp.model.base.enums.OperateTypeEnum;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 客户操作日志
 *
 * @author heyangyang
 * @since 2022-03-17
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface CrmOperationLog {

    /**
     * @return 操作类型
     */
    OperateTypeEnum operateType() default OperateTypeEnum.EDIT;

}
