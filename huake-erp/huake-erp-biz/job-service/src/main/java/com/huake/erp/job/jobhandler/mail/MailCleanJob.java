package com.huake.erp.job.jobhandler.mail;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.mail.api.feign.RemoteMailOperationService;
import com.huake.erp.mail.api.feign.RemoteMailReceiveInfoService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;


/**
 * 邮件清理定时任务
 *
 * @author xiaokang
 * @since 2024-01-17
 */
@Slf4j
@Component
public class MailCleanJob {

    @Resource
    private RemoteMailReceiveInfoService remoteMailReceiveInfoService;

    @Resource
    private RemoteMailOperationService remoteMailOperationService;

    @XxlJob("mailCleanTaskJobHandler")
    public void mailCleanTaskJobHandler() {
        log.info("定时任务start【邮件清理定时任务】");
        XxlJobHelper.log("定时任务begin【邮件清理定时任务】============================{}", formatDate());
        try {
            remoteMailOperationService.cleanMails();
        } catch (Exception e) {
            log.error("mailCleanTaskJobHandler exception", e);
        } finally {
            log.info("=========== 定时任务end【邮件清理定时任务】=========== {}", formatDate());
            XxlJobHelper.log("定时任务begin【邮件清理定时任务】============================{}", formatDate());
        }
    }


    /**
     * 邮件地址清理定时任务
     */
    @XxlJob("mailAddressCleanJobHandler")
    public void mailAddressCleanJobHandler() {
        log.info("定时任务start【邮件地址清理定时任务】");
        XxlJobHelper.log("定时任务begin【邮件地址清理定时任务】============================{}", formatDate());
        try {
            remoteMailOperationService.deleteOver30dayAddress();
        } catch (Exception e) {
            log.error("mailAddressCleanJobHandler exception", e);
        } finally {
            log.info("=========== 定时任务end【邮件地址清理定时任务】=========== {}", formatDate());
            XxlJobHelper.log("定时任务begin【邮件地址清理定时任务】============================{}", formatDate());
        }
    }


    /**
     * 垃圾邮件清理job
     */
    @XxlJob("mailJunkCleanJobHandler")
    public void mailJunkCleanJobHandler() {
        log.info("定时任务start【垃圾邮件清理job定时任务】");
        XxlJobHelper.log("定时任务begin【垃圾邮件清理job定时任务】============================{}", formatDate());
        try {
            remoteMailReceiveInfoService.cleanJunkMails();
        } catch (Exception e) {
            log.error("mailJunkCleanJobHandler exception", e);
        } finally {
            log.info("=========== 定时任务end【垃圾邮件清理job定时任务】=========== {}", formatDate());
            XxlJobHelper.log("定时任务end【垃圾邮件清理job定时任务】============================{}", formatDate());
        }
    }


    private String formatDate() {
        return DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT);
    }

}
