package com.huake.erp.job.jobhandler.edm;

import com.huake.erp.edm.service.umail.EdmUmailCampaignSmartOptimizeSchedulerService;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * UMail活动智能优选推进定时任务
 * 执行频率：每5分钟
 *
 * @author 杨海生
 * @since 2026-04-08
 */
@Slf4j
@Component
public class EdmUmailCampaignSmartOptimizeJob {

    @Resource
    private EdmUmailCampaignSmartOptimizeSchedulerService smartOptimizeSchedulerService;

    @XxlJob("umailCampaignSmartOptimizeJobHandler")
    public void advanceSmartOptimize() {
        log.info("UMail活动智能优选推进开始: {}", System.currentTimeMillis());
        try {
            smartOptimizeSchedulerService.advancePendingCampaigns();
            log.info("UMail活动智能优选推进结束: {}", System.currentTimeMillis());
        } catch (Exception e) {
            log.error("UMail活动智能优选推进失败", e);
        }
    }
}
