package com.huake.erp.job.aspect;

import cn.hutool.core.util.IdUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.shaded.org.slf4j.MDC;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.After;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

import java.io.Serializable;

/**
 * xxlJob链路追踪增加
 *
 * @author heyangyang
 * @since 2025-09-18
 */

@Aspect
@Component
@Slf4j
public class XxlJobTraceIdAspect implements Serializable {

    @Pointcut("within(com.huake.erp.job.jobhandler.*..*)")
    public void xxlJobPointcut() {
        // 方法体为空，仅作为切入点标识
    }

    @Before("xxlJobPointcut()")
    public void beforeXxlJobMethod(JoinPoint joinPoint) {
        // 生成TraceId并放入MDC
        String traceId = IdUtil.fastUUID();
        MDC.put(CommonConstants.TRACE_ID, traceId);

        // 可选：记录任务开始日志
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        log.info("开始执行定时任务: {}.{}, traceId: {}", className, methodName, traceId);
    }

    @After("xxlJobPointcut()")
    public void afterXxlJobMethod(JoinPoint joinPoint) {
        log.info("定时任务执行完毕: {}.{}", joinPoint.getTarget().getClass().getSimpleName(), joinPoint.getSignature().getName());
        // 清理MDC中的TraceId
        MDC.remove(CommonConstants.TRACE_ID);
    }

}
