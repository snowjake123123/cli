package com.huake.erp.business.aspect;

import com.huake.erp.business.service.OperationPermissionCheckService;
import com.huake.erp.business.util.AspectUtil;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.Serializable;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;

/**
 * 操作权限校验
 *
 * @author heyangyang
 * @since 2025-06-10
 */
@Component
@Aspect
@Slf4j
public class OperationPermissionCheckAspect implements Serializable {

    @Resource
    private OperationPermissionCheckService operationPermissionCheckService;

    /**
     * 切点设置
     */
    @Pointcut("@annotation(com.huake.erp.common.tools.annotation.OperationPermissionCheck)")
    public void orderCheckCut() {
    }

    /**
     * 判断是否存在问题
     */
    @Around("orderCheckCut()")
    public Object check(ProceedingJoinPoint joinPoint) throws Throwable {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        Method method = AspectUtil.getMethod(joinPoint);
        OperationPermissionCheck operationPermissionCheck = method.getAnnotation(OperationPermissionCheck.class);
        if (operationPermissionCheck == null) {
            log.error("No OperationPermissionCheck annotation found on method: {}", method);
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CANCEL_CHECK_MISSING_NECESSARY_PARAMETER);
        }

        List<Long> ids = getDynamicParam(joinPoint, operationPermissionCheck);
        ErrorCodeModel check = operationPermissionCheckService.check(ids, operationPermissionCheck, user);
        if (Objects.nonNull(check)) {
            if (BaseResult.class.isAssignableFrom(method.getReturnType())) {
                return BaseResult.ofFail(check);
            } else {
                throw new ServiceException(check);
            }
        }
        return joinPoint.proceed();
    }

    /**
     * 获取动态参数
     *
     * @param joinPoint                切面
     * @param operationPermissionCheck 注解
     * @return 主键信息
     */
    private List<Long> getDynamicParam(ProceedingJoinPoint joinPoint, OperationPermissionCheck operationPermissionCheck) {
        ExpressionParser parser = new SpelExpressionParser();
        Expression expression = parser.parseExpression(operationPermissionCheck.ids());
        return AspectUtil.getIds(joinPoint, expression);
    }

}
