package com.huake.erp.mail.config.graceful;

import io.undertow.server.HandlerWrapper;
import io.undertow.server.HttpHandler;
import io.undertow.util.Headers;
import io.undertow.util.HttpString;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Undertow优雅停机处理器
 *
 * @author 杨海生
 * @since 2025-01-15
 */
@Slf4j
public class UndertowGracefulShutdownHandler implements HandlerWrapper {


    private final AtomicBoolean shuttingDown = new AtomicBoolean(false);
    private final AtomicInteger activeRequests = new AtomicInteger(0);
    @Override
    public HttpHandler wrap(HttpHandler handler) {
        return exchange -> {
            // Nacos注销存在传播延迟，本机门禁负责拒绝仍命中当前实例的新请求。
            if (shuttingDown.get()) {
                exchange.setStatusCode(HttpStatus.SERVICE_UNAVAILABLE.value());
                exchange.getResponseHeaders().put(new HttpString("Connection"), "close");
                exchange.getResponseHeaders().put(Headers.RETRY_AFTER, "5");
                exchange.endExchange();
                return;
            }

            // 该计数仅用于诊断，异步分发请求由Undertow原生优雅停机负责排空。
            activeRequests.incrementAndGet();
            try {
                handler.handleRequest(exchange);
            } finally {
                activeRequests.decrementAndGet();
            }
        };
    }

    /**
     * 开始优雅停机
     */
    public void startShutdown() {
        if (shuttingDown.compareAndSet(false, true)) {
            log.info("已开启本机停机门禁，当前诊断活跃请求数: {}", activeRequests.get());
        }
    }

    /**
     * 获取当前活跃请求数
     */
    public int getActiveRequests() {
        return activeRequests.get();
    }

    /**
     * 是否正在停机
     */
    public boolean isShuttingDown() {
        return shuttingDown.get();
    }

}
