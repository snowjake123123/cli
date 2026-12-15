package com.huake.erp.job.jobhandler.edm;

import com.huake.erp.edm.service.umail.EdmUmailCampaignLocalDispatchService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 开发环境UMail活动本地任务分发定时器
 *
 * @author 杨海生
 * @since 2026-04-03
 */
@Slf4j
@Component
@Profile("dev")
@ConditionalOnProperty(value = "umail.local-dispatch.dev-schedule.enabled", havingValue = "true")
public class EdmUmailCampaignLocalDispatchDevScheduler {

    private final AtomicBoolean dispatching = new AtomicBoolean(false);

    @Resource
    private EdmUmailCampaignLocalDispatchService localDispatchService;

    @Resource(name = "umailCampaignLocalDispatchTaskExecutor")
    private Executor taskExecutor;

    /**
     * 定时器只负责尝试触发，若上一次还未结束则直接丢弃本次触发，避免任务堆积
     */
    @Scheduled(
            fixedRateString = "${umail.local-dispatch.dev-schedule.fixed-rate-ms:30000}",
            initialDelayString = "${umail.local-dispatch.dev-schedule.initial-delay-ms:10000}"
    )
    public void scheduleDispatchPendingTasks() {
        if (!dispatching.compareAndSet(false, true)) {
            log.info("开发环境UMail活动本地任务分发仍在执行中，跳过本次触发");
            return;
        }
        try {
            taskExecutor.execute(this::doDispatchPendingTasks);
        } catch (Exception e) {
            dispatching.set(false);
            log.error("开发环境UMail活动本地任务分发投递失败", e);
        }
    }

    /**
     * 实际分发逻辑放在线程池中执行，避免阻塞调度线程
     */
    private void doDispatchPendingTasks() {
        log.info("开发环境UMail活动本地任务分发开始: {}", System.currentTimeMillis());
        try {
            localDispatchService.dispatchPendingTasks();
        } catch (Exception e) {
            log.error("开发环境UMail活动本地任务分发失败", e);
        } finally {
            log.info("开发环境UMail活动本地任务分发结束: {}", System.currentTimeMillis());
            dispatching.set(false);
        }
    }
}
