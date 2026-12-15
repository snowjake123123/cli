package com.huake.erp.system.service;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.model.system.entity.SysScheduleExecute;
import com.huake.erp.model.system.entity.SysScheduleInfo;
import com.huake.erp.system.dao.SysScheduleExecuteMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * 日程执行计划表(SysScheduleExecute)表服务实现类
 *
 * @author sunxk
 * @since 2023-08-03
 */
@Slf4j
@Service
public class SysScheduleExecuteService extends ServiceImpl<SysScheduleExecuteMapper, SysScheduleExecute> {


    /**
     * 生成日程执行计划
     */
    public void generateExecutePlan(SysScheduleInfo scheduleRemind) {
        // 日程开始时间
        Date calendarTime = scheduleRemind.getCalendarTime();
        // 提醒时间
        DateTime remindTime = DateUtil.offsetMinute(calendarTime, -scheduleRemind.getEarlyRemindMinute());
        // 计算执行的所有日期
        SysScheduleExecute scheduleExecute = new SysScheduleExecute();
        scheduleExecute.setScheduleId(scheduleRemind.getScheduleId());
        // 执行日期
        scheduleExecute.setExecuteTime(calendarTime);
        // 提醒时间
        if (Boolean.TRUE.equals(scheduleRemind.getIsRemind())) {
            // 保留提前提醒计算后的完整日期，凌晨日程的提醒可能落在前一天。
            scheduleExecute.setRemindTime(remindTime);
        }
        scheduleExecute.setExecuteStatus(false);
        // 批量入库
        super.save(scheduleExecute);
    }


    /**
     * 重新生成新的执行计划
     *
     * @param scheduleRemind 日程信息
     */
    public void reGenerateExecutePlan(SysScheduleInfo scheduleRemind) {
        // 先删除旧执行计划
        deleteExecutePlanByScheduleId(Lists.newArrayList(scheduleRemind.getScheduleId()));
        // 重新生成新的执行计划
        generateExecutePlan(scheduleRemind);
    }

    /**
     * 删除日程的执行计划
     *
     * @param scheduleIds 日程id
     */
    public void deleteExecutePlanByScheduleId(List<Long> scheduleIds) {
        baseMapper.deleteScheduleExecutePlan(scheduleIds);
    }

    /**
     * 查询当前时间需要提醒的所有日程
     *
     * @return #{@link SysScheduleInfo}
     */
    public List<SysScheduleExecute> getNeedRemindSchedule() {
        return baseMapper.getNeedRemindSchedule();
    }


    /**
     * 更新提醒状态
     *
     * @param executeIds    日程执行计划ids
     * @param executeStatus 提醒状态
     */
    public void updateExecuteStatus(List<Long> executeIds, Boolean executeStatus) {
        baseMapper.updateExecuteStatus(executeIds, executeStatus);
    }

}


