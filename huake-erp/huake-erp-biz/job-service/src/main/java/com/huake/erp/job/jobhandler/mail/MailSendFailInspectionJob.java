package com.huake.erp.job.jobhandler.mail;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.mail.api.feign.RemoteMailSendLogService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;


/**
 * 邮件发送异常-补偿任务
 *
 * @author xiaokang
 * @since 2024-05-09
 */
@Slf4j
@Component
public class MailSendFailInspectionJob {

    @Resource
    private RemoteMailSendLogService remoteMailSendLogService;


    @XxlJob("sendFailInspectionHandler")
    public void sendFailInspectionHandler() {
        log.info("定时任务end【邮件发送异常-补偿任务】 start");
        XxlJobHelper.log("定时任务begin【邮件发送异常-补偿任务】============================{}", formatDate());
        try {
            log.info("定时任务end【邮件发送异常-补偿任务】begin - {}", formatDate());
            remoteMailSendLogService.sendFailedInspection();
        } catch (Exception e) {
            log.error("mailSendLogHandler exception", e);
        } finally {
            log.info("定时任务end【邮件发送异常-补偿任务】end - {}", formatDate());
            XxlJobHelper.log("定时任务begin【邮件发送异常-补偿任务】============================{}", formatDate());
        }
    }


    private String formatDate() {
        return DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT);
    }

}
