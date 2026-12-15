package com.huake.erp.common.config;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * @author xiaokang
 * @since 2025-07-01
 */

@Slf4j
public class MonitoringThreadPoolExecutor extends ThreadPoolExecutor {

    public MonitoringThreadPoolExecutor(int corePoolSize, int maximumPoolSize, long keepAliveTime,
                                        TimeUnit unit, BlockingQueue<Runnable> workQueue) {
        super(corePoolSize, maximumPoolSize, keepAliveTime, unit, workQueue);
    }

    @Override
    protected void beforeExecute(Thread t, Runnable r) {
        super.beforeExecute(t, r);
        log.info("线程 " + t.getName() + " 开始执行任务");
    }

    @Override
    protected void afterExecute(Runnable r, Throwable t) {
        super.afterExecute(r, t);
        log.info("任务执行完毕，线程池状态: " + getStatus());
    }

    @Override
    protected void terminated() {
        super.terminated();
        log.info("线程池已终止");
    }

    public String getStatus() {
        return String.format("线程池状态: 活动线程数=%d, 完成任务数=%d, 总任务数=%d, 队列大小=%d",
                getActiveCount(), getCompletedTaskCount(), getTaskCount(), getQueue().size());
    }
}
