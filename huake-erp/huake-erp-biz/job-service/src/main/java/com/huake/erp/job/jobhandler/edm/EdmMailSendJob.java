package com.huake.erp.job.jobhandler.edm;

import com.huake.erp.edm.service.EdmEmailCampaignService;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;


/**
 * 邮件营销定时任务
 *
 * @author xiaokang
 * @since 2024-08-06
 */
@Slf4j
@Component
public class EdmMailSendJob {


    @Resource
    private EdmEmailCampaignService edmEmailCampaignService;

    @XxlJob("edmMailSendJobHandler")
    public void queryAndSend() {
        log.info("邮件营销定时任务执行开始:" + System.currentTimeMillis());
        edmEmailCampaignService.queryAndSend();
        log.info("邮件营销定时任务执行结束:" + System.currentTimeMillis());
    }

}
