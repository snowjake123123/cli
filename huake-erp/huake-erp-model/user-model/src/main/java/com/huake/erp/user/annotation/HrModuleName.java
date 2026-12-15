package com.huake.erp.user.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记HR业务实体中的业务名称字段
 * 用于操作日志自动生成操作详情
 *
 * @author lwk
 * @since 2026-06-15
 */
@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface HrModuleName {

}
