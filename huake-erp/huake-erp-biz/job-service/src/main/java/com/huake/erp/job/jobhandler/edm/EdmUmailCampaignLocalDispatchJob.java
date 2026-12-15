package com.huake.erp.job.jobhandler.edm;

import com.huake.erp.edm.service.umail.EdmUmailCampaignLocalDispatchService;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * UMail活动本地任务分发定时任务
 *
 * @author 杨海生
 * @since 2026-04-03
 */
@Slf4j
@Component
public class EdmUmailCampaignLocalDispatchJob {

    @Resource
    private EdmUmailCampaignLocalDispatchService localDispatchService;

    @XxlJob("umailCampaignLocalDispatchJobHandler")
    public void dispatchPendingTasks() {
        log.info("UMail活动本地任务分发开始: {}", System.currentTimeMillis());
        try {
            localDispatchService.dispatchPendingTasks();
            log.info("UMail活动本地任务分发结束: {}", System.currentTimeMillis());
        } catch (Exception e) {
            log.error("UMail活动本地任务分发失败", e);
        }
    }
}
