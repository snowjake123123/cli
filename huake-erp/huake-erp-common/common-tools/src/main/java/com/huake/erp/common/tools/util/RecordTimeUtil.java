package com.huake.erp.common.tools.util;

import cn.hutool.core.date.StopWatch;
import com.alibaba.ttl.TransmittableThreadLocal;
import lombok.extern.slf4j.Slf4j;

import javax.validation.constraints.NotNull;
import java.util.concurrent.TimeUnit;

/**
 * 请求耗时时间记录工具 方便性能测试和调优
 *
 * @author xiaokang
 * @since 2023-07-22
 */
@Slf4j
public final class RecordTimeUtil {

    private static final TransmittableThreadLocal<StopWatch> STOP_WATCH_THREAD_LOCAL = new TransmittableThreadLocal<>();

    /**
     * 创建计时器
     *
     * @param taskName 计时器任务名
     */
    public static void task(@NotNull String taskName) {
        StopWatch stopWatch = new StopWatch(taskName);
        STOP_WATCH_THREAD_LOCAL.set(stopWatch);
    }

    private static void task() {
        task("");
    }

    /**
     * 阶段开始计时
     *
     * @param stageName 阶段名
     */
    public static void start(String stageName) {
        try {
            StopWatch stopWatch = STOP_WATCH_THREAD_LOCAL.get();
            if (stopWatch == null) {
                task();
                stopWatch = STOP_WATCH_THREAD_LOCAL.get();
            }
            stopWatch.start(stageName);
        } catch (Exception e) {
            log.info("计时器启动状态异常");
        }

    }

    /**
     * 阶段停止计时
     */
    public static void stop() {
        try {
            StopWatch stopWatch = STOP_WATCH_THREAD_LOCAL.get();
            if (stopWatch != null) {
                stopWatch.stop();
            }
        } catch (Exception e) {
            log.info("计时器结束状态异常");
        }
    }

    /**
     * 计时器生命周期结束，打印已经记录的各阶段耗时
     */
    public static void printAndClear() {
        printAndClear(TimeUnit.MILLISECONDS);
    }

    /**
     * 计时器生命周期结束，打印已经记录的各阶段耗时
     */
    public static void printAndClear(TimeUnit timeUnit) {
        StopWatch stopWatch = STOP_WATCH_THREAD_LOCAL.get();
        if (stopWatch != null) {
            log.info("\n\n" + stopWatch.prettyPrint(timeUnit));
            STOP_WATCH_THREAD_LOCAL.remove();
        }
    }

    private RecordTimeUtil() {
    }

}

