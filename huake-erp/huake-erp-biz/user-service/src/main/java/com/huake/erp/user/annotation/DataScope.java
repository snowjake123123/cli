package com.huake.erp.user.annotation;

import cn.hutool.db.sql.LogicalOperator;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 数据权限过滤注解
 *
 * @author xiaokang
 * @since 2023-07-01
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DataScope {

    /**
     * 表的别名 如果没有别名就传表名
     */
    String[] tableAlias() default {};

    /**
     * 表字段
     */
    String[] tableColumn() default {};

    /**
     * 使用原用户的数据权限范围
     * 账号切换时使用，有的地方需要使用原始用户的数据权限，非当前检查登录的用户权限
     */
    boolean useOriginalUser() default false;

    /**
     * and or
     */
    LogicalOperator logicalOperator() default LogicalOperator.OR;

    /**
     * 是否截取最后一个右括号
     */
    boolean isSubLastQuota() default false;

}
