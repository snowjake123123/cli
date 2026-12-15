package com.huake.erp.job.jobhandler.mail;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.mail.api.feign.RemoteMailSendInfoService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 邮件定时发送任务
 *
 * @author xiaokang
 * @since 2023-10-08
 */
@Slf4j
@Component
public class MailTimedSendJob {

    @Resource
    private RemoteMailSendInfoService remoteSendInfoService;

    /**
     * 邮件定时发送任务
     */
    @XxlJob("mailTimedSendJobHandler")
    public void mailTimedSendJobHandler() {
        XxlJobHelper.log("定时任务【邮件定时发送任务】============================{}", formatDate());
        try {
            // 邮件定时发送任务
            remoteSendInfoService.sendTimeMails();
        } catch (Exception e) {
            log.error("mailTimedSendJobHandler exception", e);
        } finally {
            XxlJobHelper.log("定时任务end【邮件定时发送任务】============================{}", formatDate());
        }
    }


    private String formatDate() {
        return DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT);
    }

}
