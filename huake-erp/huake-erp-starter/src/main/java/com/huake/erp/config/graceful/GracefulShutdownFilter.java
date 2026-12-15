package com.huake.erp.config.graceful;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 主服务优雅停机流量门禁
 *
 * @author 杨海生
 * @since 2026-07-21
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GracefulShutdownFilter extends OncePerRequestFilter {

    private final AtomicBoolean shuttingDown = new AtomicBoolean(false);
    private final AtomicInteger activeRequests = new AtomicInteger(0);

    /**
     * 停机期间拒绝新请求，正常期间记录近似活跃请求数
     *
     * @param request     HTTP请求
     * @param response    HTTP响应
     * @param filterChain 过滤器链
     * @throws ServletException Servlet处理异常
     * @throws IOException      IO异常
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // Nacos注销存在传播延迟，本机门禁负责拒绝仍命中当前实例的新请求。
        if (shuttingDown.get()) {
            response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
            response.setHeader(HttpHeaders.CONNECTION, "close");
            response.setHeader(HttpHeaders.RETRY_AFTER, "5");
            return;
        }

        // 该计数仅用于停机诊断，异步请求由Tomcat原生优雅停机负责排空。
        activeRequests.incrementAndGet();
        try {
            filterChain.doFilter(request, response);
        } finally {
            activeRequests.decrementAndGet();
        }
    }

    /**
     * 开启停机流量门禁
     */
    public void startShutdown() {
        if (shuttingDown.compareAndSet(false, true)) {
            log.info("已开启主服务停机门禁，当前诊断活跃请求数: {}", activeRequests.get());
        }
    }
}
