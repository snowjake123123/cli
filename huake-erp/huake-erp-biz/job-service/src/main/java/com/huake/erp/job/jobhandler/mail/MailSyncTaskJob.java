package com.huake.erp.job.jobhandler.mail;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.mail.api.feign.RemoteMailSyncTaskService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;


/**
 * 邮件同步定时任务
 *
 * @author xiaokang
 * @since 2025-08-23
 */
@Slf4j
@Component
public class MailSyncTaskJob {

    @Resource
    private RemoteMailSyncTaskService remoteMailSyncTaskService;


    @XxlJob("mailSyncTaskJobHandler")
    public void mailSyncTaskJobHandler() {
        XxlJobHelper.log("定时任务begin【邮件同步定时任务】============================{}", formatDate());
        try {
            remoteMailSyncTaskService.executeMailSyncTask();
        } catch (Exception e) {
            log.error("mailSyncTaskJobHandler exception", e);
        } finally {
            XxlJobHelper.log("定时任务end【邮件同步定时任务】============================{}", formatDate());
        }
    }

    private String formatDate() {
        return DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT);
    }

}
