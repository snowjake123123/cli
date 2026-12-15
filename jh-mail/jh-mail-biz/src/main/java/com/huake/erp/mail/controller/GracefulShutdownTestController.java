package com.huake.erp.mail.controller;

import com.huake.erp.mail.config.graceful.UndertowGracefulShutdownConfig;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

/**
 * 优雅停机测试控制器
 *
 * @author 杨海生
 * @since 2025-01-15
 */
@Api(tags = "优雅停机测试", description = "提供优雅停机功能的测试接口")
@Slf4j
@RestController
@RequestMapping("/test")
public class GracefulShutdownTestController {

    @Resource
    private UndertowGracefulShutdownConfig shutdownConfig;

    /**
     * 模拟长时间运行的请求
     */
    @ApiOperation(value = "长时间运行请求", notes = "模拟长时间运行的请求，用于测试优雅停机功能")
    @GetMapping("/long-running")
    public Map<String, Object> longRunningRequest(
            @ApiParam(value = "请求持续时间（秒）", defaultValue = "10") @RequestParam(defaultValue = "10") int seconds) {

        long startTime = System.currentTimeMillis();
        String threadName = Thread.currentThread().getName();

        log.info("开始处理长时间请求, 线程: {}, 预计耗时: {}秒", threadName, seconds);

        try {
            // 模拟长时间处理
            Thread.sleep(seconds * 1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("请求被中断, 线程: {}", threadName);
        }

        long duration = System.currentTimeMillis() - startTime;
        log.info("长时间请求完成, 线程: {}, 实际耗时: {}ms", threadName, duration);

        Map<String, Object> result = new HashMap<>();
        result.put("message", "长时间请求完成");
        result.put("thread", threadName);
        result.put("requestDuration", duration);
        result.put("shuttingDown", shutdownConfig.isShuttingDown());
        result.put("activeRequests", shutdownConfig.getActiveRequests());

        return result;
    }

    /**
     * 快速响应的请求
     */
    @ApiOperation(value = "快速响应请求", notes = "快速响应的请求，用于测试正常请求处理")
    @GetMapping("/quick")
    public Map<String, Object> quickRequest() {
        Map<String, Object> result = new HashMap<>();
        result.put("message", "快速响应");
        result.put("timestamp", System.currentTimeMillis());
        result.put("thread", Thread.currentThread().getName());
        result.put("shuttingDown", shutdownConfig.isShuttingDown());
        result.put("activeRequests", shutdownConfig.getActiveRequests());

        return result;
    }

    /**
     * 获取当前状态
     */
    @ApiOperation(value = "获取当前状态", notes = "获取当前系统的运行状态和优雅停机状态")
    @GetMapping("/status")
    public Map<String, Object> getStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("shuttingDown", shutdownConfig.isShuttingDown());
        status.put("activeRequests", shutdownConfig.getActiveRequests());
        status.put("timestamp", System.currentTimeMillis());

        Runtime runtime = Runtime.getRuntime();
        status.put("totalMemory", runtime.totalMemory());
        status.put("freeMemory", runtime.freeMemory());
        status.put("maxMemory", runtime.maxMemory());

        return status;
    }
}