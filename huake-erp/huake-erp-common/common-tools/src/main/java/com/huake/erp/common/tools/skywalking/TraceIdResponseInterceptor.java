package com.huake.erp.common.tools.skywalking;

import org.apache.skywalking.apm.toolkit.trace.TraceContext;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class TraceIdResponseInterceptor implements HandlerInterceptor {
    private static final String TRACE_ID_RESPONSE_HEADER_KEY = "X-Jh-Trace-Id";

    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        try {
            String traceId = TraceContext.traceId();
            if (traceId != null && !traceId.isEmpty()) {
                response.addHeader(TRACE_ID_RESPONSE_HEADER_KEY, traceId);
            }
        } catch (Throwable t) {
        }

        return true;
    }
}
