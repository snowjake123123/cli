package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysScheduleUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 日程参与人关联表(SysScheduleUser)表数据库访问层
 *
 * @author sunxk
 * @since 2023-08-01
 */
@Mapper
public interface SysScheduleUserMapper extends BaseMapper<SysScheduleUser> {


    /**
     * 批量删除日程参与人关联数据
     *
     * @param scheduleIds 日程ids
     * @return int
     */
    int deleteScheduleUserRel(@Param("scheduleIds") List<Long> scheduleIds);


    @InterceptorIgnore(tenantLine = "true")
    void updateExpirationSchedule();

}

