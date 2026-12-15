package com.huake.erp.common.tools.adapter;

import cn.hutool.core.util.IdUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

import java.util.Map;
import java.util.concurrent.Callable;

/**
 * 子线程的traceId打印(装饰器模式)
 *
 * @author heyangyang
 * @since 2024-05-17
 */
@Slf4j
public class ThreadMdcAdapter {


    public static void setTraceIdIfAbsent() {
        if (MDC.get(CommonConstants.TRACE_ID) == null) {
            MDC.put(CommonConstants.TRACE_ID, generateTraceId());
        }
    }


    public static <T> Callable<T> wrap(final Callable<T> callable, final Map<String, String> context) {
        return () -> {
            if (context == null) {
                MDC.clear();
            } else {
                MDC.setContextMap(context);
            }
            setTraceIdIfAbsent();
            try {
                return callable.call();
            } catch (Exception e) {
                log.error("traceId:{}", MDC.get(CommonConstants.TRACE_ID), e);
            } finally {
                MDC.clear();
            }
            return null;
        };
    }

    public static Runnable wrap(final Runnable runnable, final Map<String, String> context) {
        return () -> {
            if (context == null) {
                MDC.clear();
            } else {
                MDC.setContextMap(context);
            }
            setTraceIdIfAbsent();
            try {
                runnable.run();
            } catch (Exception e) {
                log.error("traceId:{}", MDC.get(CommonConstants.TRACE_ID), e);
            } finally {
                MDC.clear();
            }
        };
    }

    /**
     * 获取traceId
     *
     * @return 子线程中的traceId
     */
    private static String generateTraceId() {
        return IdUtil.fastUUID();
    }
}
