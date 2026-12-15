package com.huake.erp.edm.service.umail.listener;

import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.edm.service.umail.EdmUmailCampaignLocalDispatchService;
import com.huake.erp.edm.service.umail.event.EdmUmailCampaignDispatchTriggerEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import javax.annotation.Resource;
import java.util.concurrent.RejectedExecutionException;

/**
 * UMail活动本地分发触发监听器
 *
 * @author 杨海生
 * @since 2026-04-07
 */
@Slf4j
@Component
public class EdmUmailCampaignDispatchTriggerListener {

    @Resource
    private EdmUmailCampaignLocalDispatchService localDispatchService;

    @Resource(name = "umailCampaignDispatchTriggerExecutor")
    private ThreadPoolTaskExecutor dispatchTriggerExecutor;

    /**
     * 事务提交后再异步触发一次本地分发，避免阻塞接口线程
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handleDispatchTriggerEvent(EdmUmailCampaignDispatchTriggerEvent event) {
        if (event == null || event.getCampaignId() == null) {
            return;
        }
        try {
            dispatchTriggerExecutor.execute(() -> doTrigger(event));
            log.info("UMail本地分发异步触发已提交: campaignId={}, source={}",
                    event.getCampaignId(), event.getSource());
        } catch (RejectedExecutionException e) {
            log.warn("UMail本地分发异步触发被拒绝，等待定时任务兜底: campaignId={}, source={}",
                    event.getCampaignId(), event.getSource(), e);
        } catch (Exception e) {
            log.error("UMail本地分发异步触发提交异常: campaignId={}, source={}",
                    event.getCampaignId(), event.getSource(), e);
        }
    }

    /**
     * 真正的本地分发仍复用现有服务实现
     */
    private void doTrigger(EdmUmailCampaignDispatchTriggerEvent event) {
        try {
            TenantIgnoreContext.setIgnore(true);
            try {
                localDispatchService.triggerCampaignDispatch(event.getCampaignId());
            } finally {
                TenantIgnoreContext.clear();
            }
        } catch (Exception e) {
            log.error("UMail本地分发异步触发执行失败: campaignId={}, source={}",
                    event.getCampaignId(), event.getSource(), e);
        }
    }
}
