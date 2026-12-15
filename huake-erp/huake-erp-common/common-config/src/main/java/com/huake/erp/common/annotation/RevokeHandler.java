package com.huake.erp.common.annotation;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 订单撤回处理器注解
 * <p>
 * 标记在实现了 {@link com.huake.erp.business.service.cancel.IOrderRevokeHandler} 的类上，
 * 通过 {@code billType} 或 {@code billTypes} 指定该处理器支持的单据类型。
 * 由 {@link com.huake.erp.business.service.cancel.RevokeHandlerContext} 在启动时扫描注册。
 *
 * @author heyangyang
 * @since 2025-06-25
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
public @interface RevokeHandler {

    /**
     * 单据类型
     *
     * @see BizSourceBillTypeEnum
     */
    BizSourceBillTypeEnum billType() default BizSourceBillTypeEnum.NONE;

    /**
     * 支持多个单据类型
     */
    BizSourceBillTypeEnum[] billTypes() default {};

}
