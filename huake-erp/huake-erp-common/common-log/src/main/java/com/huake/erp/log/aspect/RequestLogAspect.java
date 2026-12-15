package com.huake.erp.log.aspect;

import com.google.common.collect.Maps;
import com.huake.erp.common.tools.util.SpringProfilesUtil;
import com.huake.erp.log.annotation.LogIgnore;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.ClientTypeEnum;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ArrayUtils;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.lang.annotation.Annotation;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import static com.huake.erp.model.base.constants.SecurityCons.MESSAGE_POLLING_REQUEST_MATCHER;

/**
 * request console log aspect
 *
 * @author xiaokang
 * @since 2023-04-25
 */
@Slf4j
@Aspect
@Component
public class RequestLogAspect {


    /**
     * 拦截所有controller
     */
    @Pointcut("execution(public * com.huake.erp.*.controller..*.*(..))")
    public void requestServer() {
    }

    /**
     * around 切面
     *
     * @param proceedingJoinPoint jp
     * @return obj
     */
    @Around("requestServer()")
    public Object doAround(ProceedingJoinPoint proceedingJoinPoint) throws Throwable {
        if (SpringProfilesUtil.isProd()) {
            return proceedingJoinPoint.proceed();
        }
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes servletRequestAttributes)) {
            return proceedingJoinPoint.proceed();
        }
        HttpServletRequest request = servletRequestAttributes.getRequest();
        if (MESSAGE_POLLING_REQUEST_MATCHER.matches(request)) {
            return proceedingJoinPoint.proceed();
        }
        long start = System.currentTimeMillis();
        String uri = request.getRequestURI();
        Object clientType = request.getHeader(CommonConstants.CLIENT_TYPE) == null ? request.getAttribute(CommonConstants.CLIENT_TYPE) : request.getHeader(CommonConstants.CLIENT_TYPE);
        RequestInfo requestInfo = new RequestInfo();
        requestInfo.setClientType(Objects.isNull(clientType) ? ClientTypeEnum.web.name() : clientType.toString());
        requestInfo.setIp(request.getRemoteAddr());
        requestInfo.setUrl(request.getRequestURL().toString());
        requestInfo.setHttpMethod(request.getMethod());
        requestInfo.setClassMethod(String.format("%s.%s",
                proceedingJoinPoint.getSignature().getDeclaringTypeName(),
                proceedingJoinPoint.getSignature().getName())
        );
        requestInfo.setRequestParams(getRequestParamsByProceedingJoinPoint(proceedingJoinPoint));
        Object result = proceedingJoinPoint.proceed();
        requestInfo.setTimeCost(System.currentTimeMillis() - start);
        if (requestInfo.getTimeCost() <= 300) {
            log.info("Request Info[{}ms,{}]:{}", requestInfo.getTimeCost(), uri, formatLog(requestInfo));
        } else {
            log.warn("Request Info[{}ms,{}]:{}", requestInfo.getTimeCost(), uri, formatLog(requestInfo));
        }
        return result;
    }


    /**
     * 请求异常
     *
     * @param joinPoint jp
     * @param e         异常
     */
    @AfterThrowing(pointcut = "requestServer()", throwing = "e")
    public void doAfterThrow(JoinPoint joinPoint, Throwable e) {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        RequestErrorInfo requestErrorInfo = new RequestErrorInfo();
        if (Objects.nonNull(attributes)) {
            HttpServletRequest request = attributes.getRequest();
            Object clientType = request.getAttribute(CommonConstants.CLIENT_TYPE);
            requestErrorInfo.setIp(request.getRemoteAddr());
            requestErrorInfo.setClientType(Objects.isNull(clientType) ? ClientTypeEnum.web.name() : clientType.toString());
            requestErrorInfo.setUrl(request.getRequestURL().toString());
            requestErrorInfo.setHttpMethod(request.getMethod());
            requestErrorInfo.setClassMethod(String.format("%s.%s",
                    joinPoint.getSignature().getDeclaringTypeName(),
                    joinPoint.getSignature().getName()));
            requestErrorInfo.setRequestParams(getRequestParamsByJoinPoint(joinPoint));
            log.error("Error Request Info: {}", formatLog(requestErrorInfo), e);
        }
    }

    /**
     * 转换入参出参结构体
     *
     * @param point jp
     * @return map kv
     */

    private Map<String, Object> getRequestParamsByProceedingJoinPoint(ProceedingJoinPoint point) {
        //方法签名
        MethodSignature signature = (MethodSignature) point.getSignature();
        //参数名
        String[] paramNames = signature.getParameterNames();
        //参数值
        Object[] paramValues = point.getArgs();
        if (ArrayUtils.isEmpty(paramNames) || ArrayUtils.isEmpty(paramValues)) {
            return Maps.newHashMap();
        }
        return buildRequestParam(paramNames, paramValues, signature);
    }

    /**
     * 转换入参出参结构体
     *
     * @param joinPoint jp
     * @return map
     */
    private Map<String, Object> getRequestParamsByJoinPoint(JoinPoint joinPoint) {
        //方法签名
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        //参数名
        String[] paramNames = signature.getParameterNames();
        //参数值
        Object[] paramValues = joinPoint.getArgs();
        if (ArrayUtils.isEmpty(paramNames) || ArrayUtils.isEmpty(paramValues)) {
            return Maps.newHashMap();
        }
        return buildRequestParam(paramNames, paramValues, signature);
    }

    private Map<String, Object> buildRequestParam(String[] paramNames, Object[] paramValues) {
        Map<String, Object> requestParams = new LinkedHashMap<>();
        for (int i = 0; i < paramNames.length; i++) {
            Object value = paramValues[i];

            //如果是文件对象
            if (value instanceof MultipartFile file) {
                value = file.getOriginalFilename();

                //序列化忽略request、response参数
            } else if (value instanceof HttpServletRequest || value instanceof HttpServletResponse) {
                continue;
            }
            requestParams.put(paramNames[i], value);
        }

        return requestParams;
    }


    private Map<String, Object> buildRequestParam(String[] paramNames, Object[] paramValues, MethodSignature methodSignature) {
        Map<String, Object> requestParams = new LinkedHashMap<>();
        Annotation[][] paramAnnotations = methodSignature.getMethod().getParameterAnnotations();

        for (int i = 0; i < paramNames.length; i++) {
            Object value = paramValues[i];
            String paramName = paramNames[i];

            // 忽略 request/response
            if (value instanceof HttpServletRequest || value instanceof HttpServletResponse) {
                continue;
            }

            // 检查是否有 @LogIgnore 注解
            boolean isIgnored = Arrays.stream(paramAnnotations[i])
                    .anyMatch(annotation -> annotation.annotationType() == LogIgnore.class);

            if (isIgnored) {
                value = "[ignored]";
            } else if (value instanceof MultipartFile file) {
                value = file.getOriginalFilename();
            }

            requestParams.put(paramName, value);
        }
        return requestParams;
    }


    private String formatLog(Object data) {
        return "\n===========request start=============\n" + data + "\n===========request end===============";
    }

    /**
     * @author xiaokang
     * @since 2023-04-25
     */
    @Data
    public static class RequestInfo {
        private String ip;
        private String clientType;
        private String url;
        private Long timeCost;
        private String httpMethod;
        private String classMethod;
        private Object requestParams;
    }

    /**
     * @author xiaokang
     * @since 2023-04-25
     */
    @Data
    public static class RequestErrorInfo {
        private String ip;
        private String clientType;
        private String url;
        private String httpMethod;
        private String classMethod;
        private Object requestParams;
    }

}
