package com.huake.erp.common.tools.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OperationPermissionCheck {

    /**
     * 实体表的类
     *
     * @return {@link Class }<{@link ? }>
     */
    Class<?> objClass() default Object.class;

    /**
     * 获取主键信息 使用SpEL表达式
     *
     * @return long
     */
    String ids() default "";

    /**
     * 级联人查询
     *
     * @return String[]
     */
    String[] cascadePeopleFields() default {"prepared_by", "create_by"};

    /**
     * 当前人查询
     *
     * @return
     */
    String[] currentPeopleFields() default {"cooperation_by"};

}
