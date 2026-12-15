package com.huake.erp.security.filter;

import cn.hutool.core.util.IdUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import org.slf4j.MDC;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * @author zhangfan
 * 增加全链路日志追踪 traceId
 */
public class LoggingFilter implements Filter {


    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String traceId = httpRequest.getHeader("X-Trace-Id");
        if (traceId == null) {
            traceId = generateTraceId();
        }

        // 将traceId放入MDC
        MDC.put(CommonConstants.TRACE_ID, traceId);

        // 添加traceId到响应头，以便跨服务传播
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        httpResponse.setHeader("X-Trace-Id", traceId);

        // 继续请求处理
        chain.doFilter(request, response);

        // 清理MDC，这一步通常不需要在Filter中做，因为Spring Security的Filter链会自动处理
        // 如果需要，可以在一个确保所有处理都完成的点（如HttpServletResponse的提交之后）清理
    }

    private String generateTraceId() {
        return IdUtil.fastUUID();
    }

}