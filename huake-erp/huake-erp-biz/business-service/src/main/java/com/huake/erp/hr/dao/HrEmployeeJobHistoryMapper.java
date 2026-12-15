package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrEmployeeJobHistory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.time.LocalDate;

/**
 * @author jiangzc
 * @since 2026-04-03
 */
@Mapper
public interface HrEmployeeJobHistoryMapper extends BaseMapper<HrEmployeeJobHistory> {


    @InterceptorIgnore(tenantLine = "true")
    void updateJobHistory(@Param("history") HrEmployeeJobHistory history);

    @InterceptorIgnore(tenantLine = "true")
    HrEmployeeJobHistory getLatestHistory(@Param("employeeId") Long employeeId);

    @InterceptorIgnore(tenantLine = "true")
    List<HrEmployeeJobHistory> getLatestHistoryByEmployeeIds(@Param("employeeIds") List<Long> employeeIds);

    /**
     * 批量读取指定业务日适用的员工入离职日期。
     *
     * @param tenantId 租户ID
     * @param orgId 组织ID
     * @param employeeIds 员工档案ID集合，不能为空
     * @param day 考勤业务日期
     * @return 每位有工作信息的员工对应的日期依据
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrEmployeeJobHistory> selectAttendanceDates(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
                                                     @Param("employeeIds") List<Long> employeeIds,
                                                     @Param("day") LocalDate day);

    @InterceptorIgnore(tenantLine = "true")
    int updateJobHistoryForImport(@Param("entitys") List<HrEmployeeJobHistory> entitys);
}
