package com.huake.erp.common.aspect;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.common.context.TenantIgnoreContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 租户忽略切面
 * 用于处理 Service 方法上的 @InterceptorIgnore 注解
 *
 * @author 杨海生
 * @since 2026年1月28日
 */
@Aspect
@Component
@Order(1) // 确保在事务注解之前执行
public class TenantIgnoreAspect {

    @Around("@annotation(interceptorIgnore) && !execution(* com.huake.erp..dao..*(..)) && !execution(* com.huake.erp.base.mapper.JhBaseMapper.*(..))")
    public Object around(ProceedingJoinPoint point, InterceptorIgnore interceptorIgnore) throws Throwable {
        boolean previousIgnore = TenantIgnoreContext.isIgnored();
        try {
            // 检查 tenantLine 属性
            if (StringUtils.hasText(interceptorIgnore.tenantLine())) {
                String tenantLine = interceptorIgnore.tenantLine();
                if ("true".equalsIgnoreCase(tenantLine) || "1".equals(tenantLine) || "on".equalsIgnoreCase(tenantLine)) {
                    TenantIgnoreContext.setIgnore(true);
                }
            }
            return point.proceed();
        } finally {
            // 恢复之前的状态，如果之前没有忽略，则清除
            if (!previousIgnore) {
                TenantIgnoreContext.clear();
            }
        }
    }
}
