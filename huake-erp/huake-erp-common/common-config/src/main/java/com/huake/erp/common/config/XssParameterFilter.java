package com.huake.erp.common.config;

import com.huake.erp.common.tools.util.XssCleanUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 请求参数（query / form-data）XSS 净化兜底（安全测试报告 VUL-09）。
 *
 * <p>{@code XssRequestBodyAdvice} 只覆盖 {@code @RequestBody} 的 JSON 对象图；
 * 若个别接口以 {@code @RequestParam}、表单或 Map 接收参数，就不会经过该 Advice。
 * 本 Filter 通过包装 {@link HttpServletRequest} 覆盖 getParameter* 系列方法，
 * 对所有字符串参数做同一套「摘除可执行片段」净化，做到接收方式无关的全局覆盖。</p>
 *
 * <p>设计约束：</p>
 * <ul>
 *   <li>不读取、不缓存请求体（body 仍由 RequestBodyAdvice 处理），文件上传不受影响；</li>
 *   <li>纯文本走 {@code risky()} 快路径，几乎零开销；</li>
 *   <li>单个参数净化出错时保留原值并记 WARN，安全组件故障不阻断业务；</li>
 *   <li>只包装请求、不捕获下游异常：下游（含业务处理）抛出的异常原样上抛，
 *       不能「换原始请求再跑一遍」，否则业务会被重复执行。</li>
 * </ul>
 *
 * @author workbuddy
 * @since 2026-11-10
 */
@Slf4j
@Component
@Order(-100)
public class XssParameterFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!(request instanceof HttpServletRequest)) {
            chain.doFilter(request, response);
            return;
        }
        chain.doFilter(new XssParameterRequestWrapper((HttpServletRequest) request), response);
    }

    private static final class XssParameterRequestWrapper extends HttpServletRequestWrapper {

        XssParameterRequestWrapper(HttpServletRequest request) {
            super(request);
        }

        @Override
        public String getParameter(String name) {
            return clean(super.getParameter(name));
        }

        @Override
        public String[] getParameterValues(String name) {
            String[] values = super.getParameterValues(name);
            if (values == null) {
                return null;
            }
            String[] cleaned = new String[values.length];
            for (int i = 0; i < values.length; i++) {
                cleaned[i] = clean(values[i]);
            }
            return cleaned;
        }

        @Override
        public Map<String, String[]> getParameterMap() {
            Map<String, String[]> original = super.getParameterMap();
            if (original == null || original.isEmpty()) {
                return original;
            }
            Map<String, String[]> result = new LinkedHashMap<>(original.size());
            for (Map.Entry<String, String[]> entry : original.entrySet()) {
                String[] values = entry.getValue();
                if (values == null) {
                    result.put(entry.getKey(), null);
                    continue;
                }
                String[] cleaned = new String[values.length];
                for (int i = 0; i < values.length; i++) {
                    cleaned[i] = clean(values[i]);
                }
                result.put(entry.getKey(), cleaned);
            }
            return Collections.unmodifiableMap(result);
        }

        @Override
        public Enumeration<String> getParameterNames() {
            return super.getParameterNames();
        }

        private static String clean(String value) {
            if (value == null || value.isEmpty()) {
                return value;
            }
            try {
                return XssCleanUtils.clean(value);
            } catch (Exception e) {
                log.warn("[xss] 请求参数净化失败，保留原值", e);
                return value;
            }
        }
    }
}
