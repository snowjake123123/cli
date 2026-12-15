package com.huake.erp.user.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 权限控制注解 包含人 岗位 部门
 * 使用或 的关系来处理
 * 使用
 *
 * @author heyangyang
 * @date 2024-12-06
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AccessControl {

    /**
     * 是否查询岗位
     *
     */
    boolean post() default false;

    /**
     * 是否查询部门
     *
     */
    boolean dept() default false;

    /**
     * 是否穿透到子级用户
     *
     */
    boolean whetherPenetrateSubLevel() default true;

}
