package com.huake.erp.business.util;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;


/**
 * 可动态追加 Header 的 Request 包装器
 * 解决 HttpServletRequest 没有 setHeader 方法的问题
 *
 * @author heyangyang
 */
public class RequestHeaderWrapperUtil extends HttpServletRequestWrapper {

    /**
     * 额外添加/覆盖的 header
     */
    private final Map<String, String> customHeaders;

    public RequestHeaderWrapperUtil(HttpServletRequest request) {
        super(request);
        this.customHeaders = new HashMap<>();
    }

    /**
     * 添加或覆盖一个 header
     */
    public void setHeader(String name, String value) {
        customHeaders.put(name, value);
    }

    @Override
    public String getHeader(String name) {
        // 优先取我们自定义的值
        if (customHeaders.containsKey(name)) {
            return customHeaders.get(name);
        }
        return super.getHeader(name);
    }

    @Override
    public java.util.Enumeration<String> getHeaders(String name) {
        if (customHeaders.containsKey(name)) {
            return Collections.enumeration(Collections.singletonList(customHeaders.get(name)));
        }
        return super.getHeaders(name);
    }

    @Override
    public java.util.Enumeration<String> getHeaderNames() {
        java.util.List<String> names = Collections.list(super.getHeaderNames());
        names.addAll(customHeaders.keySet());
        return Collections.enumeration(names);
    }
}
