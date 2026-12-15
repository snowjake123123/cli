package com.huake.erp.job.jobhandler.system;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.user.service.SysTrialApplyService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 试用过期 job
 *
 * @author lwk
 * @since 2025-08-26
 */
@Slf4j
@Component
public class SysTrialExpirationJob {

    @Resource
    private SysTrialApplyService sysTrialApplyService;


    /**
     * 日程信息 定时任务
     */
    @XxlJob("sysTrialExpirationHandler")
    public void sysTrialExpirationHandler() {
        XxlJobHelper.log("定时任务【试用账号过期】{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_PATTERN));
        log.info("=========== 定时任务start 【试用账号过期】{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_FORMATTER));
        sysTrialApplyService.handleExpire();
        log.info("=========== 定时任务end 【试用账号过期】{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_FORMATTER));
        XxlJobHelper.handleSuccess();
    }


}
