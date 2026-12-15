package com.huake.erp.file.annotation;

import com.huake.erp.model.base.enums.FileObjTypeEnum;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @author zhangfan
 * @since 2024-05-23
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
public @interface FileObjTypeData {
    /**
     * 文件类型
     *
     * @see FileObjTypeEnum
     */
    FileObjTypeEnum[] objType() default {};
}
