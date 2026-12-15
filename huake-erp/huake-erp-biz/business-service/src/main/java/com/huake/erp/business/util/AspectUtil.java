package com.huake.erp.business.util;

import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.context.expression.MethodBasedEvaluationContext;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.TypedValue;
import org.springframework.util.ObjectUtils;

import java.io.Serializable;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * 公共方法
 *
 * @author heyangyang
 * @since 2025-06-10
 */
@Slf4j
public class AspectUtil implements Serializable {

    private static final ParameterNameDiscoverer PARAMETER_NAME_DISCOVERER = new DefaultParameterNameDiscoverer();

    /**
     * 获取方法
     *
     * @param joinPoint 切面信息
     * @return 方法
     */
    public static Method getMethod(ProceedingJoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String methodName = signature.getMethod().getName();
        Class<?>[] parameterTypes = signature.getMethod().getParameterTypes();
        try {
            return joinPoint.getTarget().getClass().getDeclaredMethod(methodName, parameterTypes);
        } catch (NoSuchMethodException e) {
            log.error("getMethod error ", e);
            throw new ServiceException(CommonErrorCode.NO_SUCH_METHOD);
        }
    }

    /**
     * 获取主键信息
     *
     * @param joinPoint  切面信息
     * @param expression spel表达式
     * @return 主键信息
     */
    public static List<Long> getIds(ProceedingJoinPoint joinPoint, Expression expression) {
        EvaluationContext context = new MethodBasedEvaluationContext(TypedValue.NULL, AspectUtil.getMethod(joinPoint),
                joinPoint.getArgs(), PARAMETER_NAME_DISCOVERER);
        Object value = expression.getValue(context);
        if (Objects.isNull(value)) {
            return Lists.newArrayList();
        } else if (value instanceof Long id) {
            return Lists.newArrayList(id);
        } else if (value instanceof Collection<?> idList) {
            return idList.stream().filter(Objects::nonNull)
                    .map(ObjectUtils::nullSafeToString)
                    .map(Long::valueOf).toList();
        }
        return Lists.newArrayList();
    }

}
