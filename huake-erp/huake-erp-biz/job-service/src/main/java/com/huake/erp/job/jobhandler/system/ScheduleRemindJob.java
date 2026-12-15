package com.huake.erp.job.jobhandler.system;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.system.service.SysScheduleInfoService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 日程提醒 job
 *
 * @author xiaokang
 * @since 2023-08-02
 */
@Slf4j
@Component
public class ScheduleRemindJob {

    @Resource
    private SysScheduleInfoService scheduleInfoService;


    /**
     * 日程信息 定时任务
     */
    @XxlJob("scheduleRemindJobHandler")
    public void scheduleRemindJobHandler() {
        XxlJobHelper.log("定时任务【日程提醒】{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_PATTERN));
        String successMsg = scheduleInfoService.doScheduleRemind();
        XxlJobHelper.handleSuccess(successMsg);
    }


}
