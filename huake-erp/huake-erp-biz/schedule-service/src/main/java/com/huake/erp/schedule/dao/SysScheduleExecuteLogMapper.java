package com.huake.erp.schedule.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.schedule.entity.SysScheduleExecuteLog;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 周期规则表 Mapper 接口
 *
 * @author lwk
 * @date 2024/10/07
 */
@Mapper
public interface SysScheduleExecuteLogMapper extends BaseMapper<SysScheduleExecuteLog> {

    @InterceptorIgnore(tenantLine = "true")
    @MapKey("schedule_id")
    Map<Long, Map<Long, Long>> selectLimitedCount(@Param("scheduleIds") List<Long> scheduleIds);

}




