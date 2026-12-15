package com.huake.erp.job.jobhandler.edm;

import com.huake.erp.edm.service.umail.EdmUmailStatSyncService;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * UMail活动统计同步定时任务
 * 执行频率：每15分钟
 *
 * @author lwk
 * @since 2025-03-16
 */
@Slf4j
@Component
public class EdmUmailCampaignStatSyncJob {

    @Resource
    private EdmUmailStatSyncService edmUmailStatSyncService;

    @XxlJob("umailCampaignStatSyncJobHandler")
    public void syncCampaignStat() {
        log.info("UMail活动统计同步任务执行开始: {}", System.currentTimeMillis());
        try {
            edmUmailStatSyncService.syncCampaignStat();
            log.info("UMail活动统计同步任务执行结束: {}", System.currentTimeMillis());
        } catch (Exception e) {
            log.error("UMail活动统计同步任务执行失败", e);
        }
    }
}
