package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrEmployeeFileJob;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-04-01
 */
@Mapper
public interface HrEmployeeFileJobMapper extends BaseMapper<HrEmployeeFileJob> {

    @InterceptorIgnore(tenantLine = "true")
    HrEmployeeFileJob getJobByEmployeeId(@Param("employeeId") Long employeeId);

    @InterceptorIgnore(tenantLine = "true")
    List<HrEmployeeFileJob> getJobByEmployeeIds(@Param("employeeIds") List<Long> employeeIds);

    @InterceptorIgnore(tenantLine = "true")
    int updateEmployeeStatus(@Param("employeeId") Long employeeId,
                             @Param("expectedEmployeeStatus") Integer expectedEmployeeStatus,
                             @Param("employeeStatus") Integer employeeStatus, @Param("leaveDate") Date leaveDate);

    /**
     * 批量按期望任职状态办理离职，任一行发生并发变化由调用方整体回滚。
     *
     * @param orgId 可信组织ID
     * @param jobs 已校验的员工工作信息及原状态
     * @param leaveDate 离职生效日期
     * @return 实际更新行数
     */
    int resignEmployees(@Param("orgId") Long orgId, @Param("jobs") List<HrEmployeeFileJob> jobs,
                        @Param("leaveDate") Date leaveDate);

    @InterceptorIgnore(tenantLine = "true")
    void updateEmployeeRegularBatch(@Param("needUpdateJobs") List<HrEmployeeFileJob> needUpdateJobs);

    @InterceptorIgnore(tenantLine = "true")
    int updateJobForImport(@Param("entitys") List<HrEmployeeFileJob> entitys);
}
