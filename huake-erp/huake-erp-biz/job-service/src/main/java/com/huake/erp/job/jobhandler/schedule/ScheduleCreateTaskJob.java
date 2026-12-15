package com.huake.erp.job.jobhandler.schedule;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.schedule.service.SysScheduleRuleService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;


/**
 * 周期规则创建下一天待执行任务
 *
 * @author lw
 * @since 2024-10-17
 */
@Slf4j
@Component
public class ScheduleCreateTaskJob {

    @Resource
    private SysScheduleRuleService sysScheduleRuleService;


    @XxlJob("scheduleCreateTaskHandler")
    public void scheduleCreateTaskHandler() {
        log.info("=========== 定时任务start 【周期规则统一生成任务】");
        XxlJobHelper.log("定时任务begin【周期规则统一生成任务】============================{}", formatDate());
        try {
            sysScheduleRuleService.checkAndCreateXxlJobInfo();
        } catch (Exception e) {
            log.error("ScheduleCreateTaskJob exception ", e);
        } finally {
            log.info("=========== 定时任务end【周期规则统一生成任务】=========== {}", formatDate());
            XxlJobHelper.log("定时任务end【周期规则统一生成任务】============================{}", formatDate());
        }
    }

    private String formatDate() {
        return DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT);
    }

}
