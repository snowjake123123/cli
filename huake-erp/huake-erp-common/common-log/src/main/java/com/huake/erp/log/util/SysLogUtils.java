package com.huake.erp.log.util;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.URLUtil;
import cn.hutool.extra.servlet.ServletUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONUtil;
import com.huake.erp.log.annotation.LogIgnore;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.system.entity.SysLog;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.LocalVariableTableParameterNameDiscoverer;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.Objects;

/**
 * 系统日志工具类
 *
 * @author liuzhouyang
 * @since 2023-01-01
 */
@Slf4j
@UtilityClass
public class SysLogUtils {

    /**
     * 构造当前日志对象
     *
     * @param logEnumType 操作类型
     * @param param       请求参数
     * @return SysLog 对象
     */
    public SysLog getSysLog(SecurityUserInfo user, LogEnumType logEnumType, String param) {
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (Objects.isNull(requestAttributes)) {
            return null;
        }
        HttpServletRequest request = ((ServletRequestAttributes) requestAttributes).getRequest();
        SysLog sysLog = new SysLog();
        String traceId = MDC.get("traceId");
        sysLog.setTraceId(traceId);
        sysLog.setTenantId(user.getTenantId());
        sysLog.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        sysLog.setLogType(logEnumType.getType());
        sysLog.setRemoteAddr(ServletUtil.getClientIP(request));
        sysLog.setRequestUri(URLUtil.getPath(request.getRequestURI()));
        sysLog.setMethod(request.getMethod());
        sysLog.setUserAgent(request.getHeader(HttpHeaders.USER_AGENT));
        sysLog.setParams(param);
        sysLog.setCreateBy(user.getUserId());
        sysLog.setUpdateBy(user.getUserId());
        sysLog.setCreateTime(new Date());
        sysLog.setUpdateTime(new Date());
        return sysLog;
    }

    /**
     * 获取spel 定义的参数值
     *
     * @param context 参数容器
     * @param key     key
     * @param clazz   需要返回的类型
     * @param <T>     返回泛型
     * @return 参数值
     */
    public <T> T getValue(EvaluationContext context, String key, Class<T> clazz) {
        SpelExpressionParser spelExpressionParser = new SpelExpressionParser();
        Expression expression = spelExpressionParser.parseExpression(key);
        return expression.getValue(context, clazz);
    }

    /**
     * 获取参数容器
     *
     * @param arguments       方法的参数列表
     * @param signatureMethod 被执行的方法体
     * @return 装载参数的容器
     */
    public EvaluationContext getContext(Object[] arguments, Method signatureMethod) {
        String[] parameterNames = new LocalVariableTableParameterNameDiscoverer().getParameterNames(signatureMethod);
        EvaluationContext context = new StandardEvaluationContext();
        if (parameterNames == null) {
            return context;
        }
        for (int i = 0; i < arguments.length; i++) {
            context.setVariable(parameterNames[i], arguments[i]);
        }
        return context;
    }

    /**
     * 获取目标方法的参数值
     *
     * @param arguments       请求参数数组
     * @param signatureMethod 目标方法
     * @return 格式化为json 格式的
     */

    public String getArgsValue(Object[] arguments, Method signatureMethod) {

        String urlKey = "url";
        String[] parameterNames = new LocalVariableTableParameterNameDiscoverer().getParameterNames(signatureMethod);
        HashMap<String, Object> params = new HashMap<>();
        if (parameterNames == null) {
            return CharSequenceUtil.EMPTY;
        }
        Annotation[][] parameterAnnotations = signatureMethod.getParameterAnnotations();
        for (int i = 0; i < arguments.length; i++) {
            boolean ignored = Arrays.stream(parameterAnnotations[i])
                    .anyMatch(annotation -> annotation.annotationType() == LogIgnore.class);
            params.put(parameterNames[i], ignored ? "[ignored]" : arguments[i]);
        }
        HttpServletRequest request;
        try {
            request = ((ServletRequestAttributes) Objects.requireNonNull(
                    RequestContextHolder.getRequestAttributes())).getRequest();
        } catch (Exception e) {
            log.error("获取请求参数失败", e);
            return CharSequenceUtil.EMPTY;
        }
        Object urlParam = HttpUtil.toParams(request.getParameterMap());
        if (ObjectUtil.isNotNull(urlParam)) {
            params.put(urlKey, urlParam);
        }
        return JSONUtil.toJsonStr(params);
    }

}
