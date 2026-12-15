package com.huake.erp.common.config.agent;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * AI Agent 请求包装：允许在服务端补充请求头（如 MenuKey），供既有数据权限组件按 ERP 页面口径读取
 *
 * @author kian
 * @since 2026-10-20
 */
public class AgentRequestWrapper extends HttpServletRequestWrapper {

    /** 服务端补充的请求头，名称不区分大小写 */
    private final Map<String, String> extraHeaders = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    /** 服务端屏蔽的客户端请求头，名称不区分大小写 */
    private final Set<String> hiddenHeaders = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

    /**
     * 构造包装请求
     *
     * @param request 原始请求
     */
    public AgentRequestWrapper(HttpServletRequest request) {
        super(request);
    }

    /**
     * 设置（覆盖）请求头
     *
     * @param name  名称
     * @param value 值
     */
    public void putHeader(String name, String value) {
        hiddenHeaders.remove(name);
        extraHeaders.put(name, value);
    }

    /**
     * 屏蔽请求头：客户端携带的同名头不再可见
     *
     * @param name 名称
     */
    public void removeHeader(String name) {
        extraHeaders.remove(name);
        hiddenHeaders.add(name);
    }

    @Override
    public String getHeader(String name) {
        if (extraHeaders.containsKey(name)) {
            return extraHeaders.get(name);
        }
        if (hiddenHeaders.contains(name)) {
            return null;
        }
        return super.getHeader(name);
    }

    @Override
    public Enumeration<String> getHeaders(String name) {
        if (extraHeaders.containsKey(name)) {
            return Collections.enumeration(Collections.singletonList(extraHeaders.get(name)));
        }
        if (hiddenHeaders.contains(name)) {
            return Collections.emptyEnumeration();
        }
        return super.getHeaders(name);
    }

    @Override
    public Enumeration<String> getHeaderNames() {
        Set<String> names = new LinkedHashSet<>(extraHeaders.keySet());
        Enumeration<String> origin = super.getHeaderNames();
        while (origin != null && origin.hasMoreElements()) {
            String name = origin.nextElement();
            if (!hiddenHeaders.contains(name)) {
                names.add(name);
            }
        }
        return Collections.enumeration(names);
    }
}
