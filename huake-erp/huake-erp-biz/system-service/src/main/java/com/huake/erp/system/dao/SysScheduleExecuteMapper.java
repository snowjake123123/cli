package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysScheduleExecute;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 日程执行计划表(SysScheduleExecute)表数据库访问层
 *
 * @author sunxk
 * @since 2023-08-03
 */
@Mapper
public interface SysScheduleExecuteMapper extends BaseMapper<SysScheduleExecute> {

    /**
     * 查询今天需要提醒的所有日程
     *
     * @return #{@link SysScheduleInfo}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysScheduleExecute> getNeedRemindSchedule();

    /**
     * 删除日程执行计划
     *
     * @param scheduleIds 日程ids
     * @return int
     */
    int deleteScheduleExecutePlan(@Param("scheduleIds") List<Long> scheduleIds);

    /**
     * 更新提醒状态
     *
     * @param executeIds    日程执行计划ids
     * @param executeStatus 提醒状态
     * @return int
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateExecuteStatus(@Param("executeIds") List<Long> executeIds, @Param("executeStatus") Boolean executeStatus);

}

