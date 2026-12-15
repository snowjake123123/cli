package com.huake.erp.model.base.annotation;


import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.RedisCachePreFixEnum;
import com.huake.erp.model.base.enums.TablePreFixEnum;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 批量修改记录注解
 *
 * @author kimi
 * @since 2022-02-13
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface SysBatchEdit {

    /**
     * @return 操作类型
     */
    OperateTypeEnum operateType() default OperateTypeEnum.EDIT;

    /**
     * @return 类
     */
    Class<? extends EditBase> cla() default EditBase.class;

    /**
     * @return 表名前缀
     */
    TablePreFixEnum tablePreFix();

    /**
     * @return 缓存前缀
     */
    RedisCachePreFixEnum keyPreFix();

    /**
     * service 类对象
     *
     * @return 类对象
     */
    Class<?> beanClass() default Object.class;

    /**
     * @return 方法名
     */
    String method();
}

