package com.huake.erp.job.jobhandler.schedule;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.model.base.enums.ScheduleEndTypeEnum;
import com.huake.erp.schedule.event.ScheduleEvent;
import com.huake.erp.schedule.service.SysScheduleRuleService;
import com.huake.erp.schedule.vo.ScheduleExecutorParamVo;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;
import java.util.Objects;


/**
 * 周期规则统一事件分发任务
 *
 * @author lw
 * @since 2024-10-17
 */
@Slf4j
@Component
public class ScheduleCommonJob {

    @Resource
    private SysScheduleRuleService sysScheduleRuleService;


    @XxlJob("scheduleCommonHandler")
    public void scheduleCommonHandler() {
        log.info("=========== 定时任务start 【周期规则统一执行任务】");
        XxlJobHelper.log("定时任务begin【周期规则统一执行任务】============================{}", formatDate());
        try {
            String jobParam = XxlJobHelper.getJobParam();
            log.info("定时任务【周期规则统一执行任务】已执行，执行时间：{}，执行参数：{}", formatDate(), jobParam);
            // 插入执行日志
            ScheduleExecutorParamVo executorParamVo = JSON.parseObject(jobParam, ScheduleExecutorParamVo.class);
            if (Objects.nonNull(executorParamVo.getScheduleEndType()) && ScheduleEndTypeEnum.LIMIT.getValue().equals(executorParamVo.getScheduleEndType())) {
                sysScheduleRuleService.insertScheduleExecuteLog(executorParamVo);
            }
            // 发布事件
            SpringUtil.publishEvent(new ScheduleEvent(executorParamVo));
        } catch (Exception e) {
            log.error("ScheduleCreateTaskJob exception ", e);
        } finally {
            log.info("=========== 定时任务end【周期规则统一执行任务】=========== {}", formatDate());
            XxlJobHelper.log("定时任务end【周期规则统一执行任务】============================{}", formatDate());
        }
    }

    private String formatDate() {
        return DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT);
    }

}
