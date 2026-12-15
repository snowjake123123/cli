package com.huake.erp.business.aspect;

import com.huake.erp.business.service.FreezeDataVerificationService;
import com.huake.erp.business.util.AspectUtil;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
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
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;

/**
 * 冻结注解类
 *
 * @author heyangyang
 * @since 2024-11-18
 */
@Component
@Aspect
@Slf4j
public class OrderFreezeCheckAspect {

    @Resource
    private FreezeDataVerificationService freezeDataVerificationService;

    /**
     * 切点设置
     */
    @Pointcut("@annotation(com.huake.erp.common.tools.annotation.CancelOrderOperateCheck)")
    public void orderCheckCut() {
    }

    /**
     * 判断是否存在问题
     */
    @Around("orderCheckCut()")
    public Object check(ProceedingJoinPoint joinPoint) throws Throwable {
        Method method = AspectUtil.getMethod(joinPoint);
        CancelOrderOperateCheck cancelOrderOperateCheck = method.getAnnotation(CancelOrderOperateCheck.class);
        if (cancelOrderOperateCheck == null) {
            log.error("No OrderFreezeCheck annotation found on method: {}", method);
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CANCEL_CHECK_MISSING_NECESSARY_PARAMETER);
        }

        List<Long> ids = getDynamicParam(joinPoint, cancelOrderOperateCheck);
        ErrorCodeModel check = freezeDataVerificationService.check(ids, cancelOrderOperateCheck.objClass(), cancelOrderOperateCheck.statusColumn());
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
     * 动态获取参数
     *
     * @param joinPoint               切点
     * @param cancelOrderOperateCheck 注解信息
     * @return 参数集合
     */
    private List<Long> getDynamicParam(ProceedingJoinPoint joinPoint, CancelOrderOperateCheck cancelOrderOperateCheck) {
        ExpressionParser parser = new SpelExpressionParser();
        Expression expression = parser.parseExpression(cancelOrderOperateCheck.ids());
        return AspectUtil.getIds(joinPoint, expression);
    }
}
