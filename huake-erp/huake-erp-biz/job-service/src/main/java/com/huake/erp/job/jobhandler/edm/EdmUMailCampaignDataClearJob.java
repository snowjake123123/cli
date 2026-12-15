package com.huake.erp.job.jobhandler.edm;

import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.edm.service.umail.EdmUMailDataClearService;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * umail营销数据清理job
 *
 * @author xiaokang
 * @since 2026-03-30
 */
@Slf4j
@Component
public class EdmUMailCampaignDataClearJob {

    @Resource
    private EdmUMailDataClearService uMailDataClearService;

    @XxlJob("uMailCampaignDataClearJobHandler")
    public void uMailCampaignDataClearJobHandler() {
        log.info("UMails 活动数据清理job 开始 : {}", System.currentTimeMillis());
        try {
            TenantIgnoreContext.setIgnore(true);
            uMailDataClearService.clear();
            log.info("UMails 活动数据清理job 结束: {}", System.currentTimeMillis());
        } catch (Exception e) {
            log.error("UMails 活动数据清理job 失败", e);
        } finally {
            TenantIgnoreContext.clear();
        }
    }
}
