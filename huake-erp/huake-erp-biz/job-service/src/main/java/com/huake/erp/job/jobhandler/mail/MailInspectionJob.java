package com.huake.erp.job.jobhandler.mail;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.mail.api.feign.RemoteMailOperationService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;


/**
 * 邮件账号巡检
 */
@Slf4j
@Component
public class MailInspectionJob {

    @Resource
    private RemoteMailOperationService remoteMailOperationService;


    @XxlJob("mailInspectionJobHandler")
    public void mailInspectionJobHandler() {
        log.info("=========== 定时任务start 【邮件账号巡检】");
        XxlJobHelper.log("定时任务begin【邮件账号巡检】============================{}", formatDate());
        remoteMailOperationService.mailInspectionJobHandler();
        XxlJobHelper.log("定时任务end【邮件账号巡检】============================{}", formatDate());
    }


    private String formatDate() {
        return DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT);
    }

}
