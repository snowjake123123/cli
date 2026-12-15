package com.huake.erp.log.aspect;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.event.SysLogProducer;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.log.util.SysLogUtils;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * 操作日志使用spring event异步入库
 *
 * @author liuzhouyang
 * @since 2023-01-01
 */
@Aspect
@Slf4j
@Component
public class SysLogAspect {

    @Resource
    private SysLogProducer sysLogProducer;

    /**
     * 拦截日志方法
     *
     * @param point  切入点
     * @param sysLog 日志注解
     * @return Object
     */
    @Around("@annotation(sysLog)")
    @SneakyThrows
    public Object around(ProceedingJoinPoint point, SysLog sysLog) {
        String title = sysLog.value();
        MethodSignature signature = (MethodSignature) point.getSignature();
        String params = SysLogUtils.getArgsValue(point.getArgs(), signature.getMethod());
        SecurityUserInfo user;
        try {
            user = SecurityUtil.getUser();
        } catch (Exception e) {
            user = new SecurityUserInfo();
            user.setUserId(CommonConstants.SYSTEM_BY);
        }
        com.huake.erp.model.system.entity.SysLog logModel = SysLogUtils.getSysLog(user, sysLog.logType(), params);
        if (Objects.isNull(logModel)) {
            log.warn("sysLogAspect around 方法参数为空, 不记录日志");
            return point.proceed();
        }
        logModel.setLogTitle(title);
        // 发送日志事件
        Long startTime = System.currentTimeMillis();
        Object obj;

        try {
            obj = point.proceed();
        } catch (Exception e) {
            if (!(e instanceof ServiceException)) {
                logModel.setLogType(LogEnumType.ERROR.getType());
                logModel.setException(e.getMessage());
                log.error(e.toString(), e);
            }
            throw e;
        } finally {
            Long endTime = System.currentTimeMillis();
            logModel.setTime(endTime - startTime);
            sysLogProducer.publishLog(logModel);
        }

        return obj;
    }

}
