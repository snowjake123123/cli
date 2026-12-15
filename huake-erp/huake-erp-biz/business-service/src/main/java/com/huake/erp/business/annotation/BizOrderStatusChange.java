package com.huake.erp.business.annotation;

import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 订单状态变更注解
 *
 * @author xiaokang
 * @since 2024-11-27
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface BizOrderStatusChange {

    /**
     * 单据映射枚举
     */
    BizOrderSourceMappingEnum orderSourceEnum();

    /**
     * 单据操作类型 新增、修改、提交、作废...
     *
     * @return #{@return OperationLogType}
     */
    BizOrderOperateTypeEnum operateType();

    /**
     * 获取主键信息 使用SpEL表达式
     *
     * @return long
     */
    String ids() default "";
}
