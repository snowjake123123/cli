package com.huake.erp.mail.checker;

import javax.validation.Constraint;
import javax.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 自定义校验注解：确保指定的字段不能同时为空
 *
 * @author 杨海生
 * @since 2025年8月8日
 */
@Documented
@Constraint(validatedBy = NotAllEmptyValidator.class)
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface NotAllEmpty {

    String message() default "指定的字段不能同时为空";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /**
     * 需要校验的字段名数组
     */
    String[] fields();
}
