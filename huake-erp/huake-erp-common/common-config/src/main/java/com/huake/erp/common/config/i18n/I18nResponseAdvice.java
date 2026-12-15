package com.huake.erp.common.config.i18n;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.fory.util.StringUtils;
import org.springframework.context.MessageSource;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Locale;

import static com.huake.erp.model.base.constants.SecurityCons.MESSAGE_POLLING_REQUEST_MATCHER;


/**
 * 国际化响应Advice
 *
 * @author xiaokang
 * @since 2025-09-19
 */
@Slf4j
@RestControllerAdvice
public class I18nResponseAdvice implements ResponseBodyAdvice<Object> {

    @Resource
    private MessageSource messageSource;

    /**
     * 将ServerHttpRequest转换为HttpServletRequest
     * 仅适用于Servlet容器环境（如Tomcat），且请求实际类型为ServletServerHttpRequest
     */
    public static HttpServletRequest convert(ServerHttpRequest serverRequest) {
        if (serverRequest instanceof ServletServerHttpRequest sr) {
            // 强制转换为Servlet环境的请求实现类
            return sr.getServletRequest();
        }
        // 非Servlet环境下抛出异常或返回null
        throw new IllegalStateException("ServerHttpRequest is not a Servlet-based request");
    }

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body,
                                  MethodParameter returnType,
                                  MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request,
                                  ServerHttpResponse response) {
        try {
            HttpServletRequest httpRequest = convert(request);
            if (MESSAGE_POLLING_REQUEST_MATCHER.matches(httpRequest)) {
                // 消息轮询接口 直接放行
                return body;
            }
            Thread thread = Thread.currentThread();

            if (body == null) {
                return null;
            }

            log.debug("I18nResponseAdvice 获取返参body类型: {}, 线程id：{}", body.getClass().getSimpleName(), thread.getId());
            if (body instanceof BaseResult<?> baseResult) {
                Locale locale = UserLocaleContextHolder.getLocale();
//            log.info("I18nResponseAdvice 获取内存国际化语言: {}, 线程id：{}", locale, thread.getId());
                String header = httpRequest.getHeader(CommonConstants.X_LANGUAGE);
//            log.info("I18nResponseAdvice 获取用户请求头国际化语言: {}, 线程id：{}", header, thread.getId());
                if (!CharSequenceUtil.equals(header, locale.toLanguageTag()) && StringUtils.isNotBlank(header)) {
                    locale = Locale.forLanguageTag(header);
                }
//            log.info("I18nResponseAdvice 获取最终国际化语言: {}, 线程id：{}", locale, thread.getId());
                // 优先取i18nKey
                String i18nKey = baseResult.getI18nKey();
                Object[] args = baseResult.getArgs();
                if (CharSequenceUtil.isBlank(i18nKey)) {
                    i18nKey = String.valueOf(baseResult.getCode());
                }
                String msg = messageSource.getMessage(i18nKey, args, baseResult.getMsg(), locale);
//            log.info("I18nResponseAdvice 获取国际化内容: {}, 线程id：{}", msg, thread.getId());
                if (CharSequenceUtil.isNotBlank(msg)) {
                    baseResult.setMsg(msg);
                }
                if (CharSequenceUtil.isBlank(baseResult.getI18nKey())) {
                    baseResult.setI18nKey(String.valueOf(baseResult.getCode()));
                }
//            log.info("I18nResponseAdvice 设置国际化返回结果: {}, 线程id：{}", baseResult, thread.getId());
                return baseResult;
            }
        } catch (Exception e) {
            log.warn("国际化处理出错");
        }
        return body;
    }

}

