package com.huake.erp.mail.config;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.IdUtil;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 全链路日志追踪过滤器
 * 从网关传递的traceId中获取追踪ID，或生成新的追踪ID
 *
 * @author 杨海生
 * @since 2025-07-15
 */
@Component
public class TraceIdFilter extends OncePerRequestFilter {

    private static final String TRACE_ID_HEADER = "X-Trace-Id";
    private static final String MDC_TRACE_ID_KEY = "traceId";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, 
                                  FilterChain filterChain) throws ServletException, IOException {
        
        // 从请求头获取traceId，如果没有则生成一个
        String traceId = request.getHeader(TRACE_ID_HEADER);
        if (CharSequenceUtil.isBlank(traceId)) {
            traceId = IdUtil.fastUUID();
        }
        
        // 设置到MDC中
        MDC.put(MDC_TRACE_ID_KEY, traceId);
        
        // 添加到响应头
        response.setHeader(TRACE_ID_HEADER, traceId);
        
        try {
            filterChain.doFilter(request, response);
        } finally {
            // 清理MDC
            MDC.remove(MDC_TRACE_ID_KEY);
        }
    }
}