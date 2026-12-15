package com.huake.erp.common.handler;

import com.huake.erp.common.tools.util.XssCleanSupport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdvice;

import java.lang.reflect.Type;

/**
 * 请求体 XSS 净化（安全测试报告 VUL-09）。
 *
 * <p>在 {@code @RequestBody} 反序列化完成、参数校验之前，对对象图里的字符串做一次净化，
 * 摘除 {@code <script>}、{@code onerror=}、{@code javascript:} 等可执行片段。
 * 一次覆盖全部写接口（报告里 19 个实测接口 + 后续新增接口），不需要逐个接口加过滤。</p>
 *
 * <p>只对 {@code @RequestBody} 生效：查询串参数、路径参数、文件上传不经过这里。
 * 查询串里的反射型 XSS 由前端输出编码解决，报告实测也为阴性。</p>
 *
 * <p>失败降级：净化过程抛异常时原样放行并记 WARN，绝不因为安全组件故障阻断业务。</p>
 *
 * @author workbuddy
 * @since 2026-11-05
 */
@Slf4j
@ControllerAdvice
public class XssRequestBodyAdvice implements RequestBodyAdvice {

    @Override
    public boolean supports(MethodParameter methodParameter, Type targetType,
                            Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public HttpInputMessage beforeBodyRead(HttpInputMessage inputMessage, MethodParameter parameter,
                                           Type targetType,
                                           Class<? extends HttpMessageConverter<?>> converterType) {
        return inputMessage;
    }

    @Override
    public Object afterBodyRead(Object body, HttpInputMessage inputMessage, MethodParameter parameter,
                                Type targetType, Class<? extends HttpMessageConverter<?>> converterType) {
        if (!XssCleanSupport.supported(body)) {
            return body;
        }
        try {
            return XssCleanSupport.clean(body);
        } catch (Exception e) {
            log.warn("请求体 XSS 净化失败，按原文放行: uri={}", parameter.getExecutable(), e);
            return body;
        }
    }

    @Override
    public Object handleEmptyBody(Object body, HttpInputMessage inputMessage, MethodParameter parameter,
                                  Type targetType, Class<? extends HttpMessageConverter<?>> converterType) {
        return body;
    }
}
