package com.huake.erp.user.annotation;

import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.user.enums.HrModuleTypeEnum;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * HR操作日志注解
 *
 * @author lwk
 * @since 2026-05-29
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface HrOperationLog {

    /**
     * @return 操作类型
     */
    OperateTypeEnum operateType() default OperateTypeEnum.EDIT;

    /**
     * @return 业务模块类型 (如 CHANNEL, LEVEL, POST_SEQ, POST)
     */
    HrModuleTypeEnum moduleType() default HrModuleTypeEnum.POST;

    /**
     * @return 用于查询旧数据的 Bean 类
     */
    Class<?> beanClass() default Object.class;

    /**
     * @return 用于查询旧数据的方法名
     */
    String method() default "getById";

    /**
     * @return 实体中代表业务编码的字段名
     */
    String codeField() default "";

    /**
     * @return 实体中代表业务名称的字段名
     */
    String nameField() default "";
}
