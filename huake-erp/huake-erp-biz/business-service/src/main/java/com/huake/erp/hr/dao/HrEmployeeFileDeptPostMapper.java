package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrEmployeeFileDeptPost;
import com.huake.erp.hr.vo.resp.HrEmployeeFileDeptPostRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * @author jiangzc
 * @since 2026-04-10
 */
@Mapper
public interface HrEmployeeFileDeptPostMapper extends BaseMapper<HrEmployeeFileDeptPost> {
    List<HrEmployeeFileDeptPostRespVo> getDeptPostListByEmployeeId(Long employeeId);

    @InterceptorIgnore(tenantLine = "true")
    List<HrEmployeeFileDeptPost> selectDeptPostByMain(@Param("employeeId") Long employeeId, @Param("isMain") Boolean isMain);

    /**
     * 按员工 id 集合批量查询部门岗位关联行（忽略租户过滤：该表历史数据 tenant_id 不全；入参来自组织过滤后的员工集合）
     *
     * @param employeeIds 员工 id 集合
     * @return 部门岗位关联行
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrEmployeeFileDeptPost> selectByEmployeeIds(@Param("employeeIds") List<Long> employeeIds);

    /**
     * 查询以指定员工ID作为直属主管或分属主管的所有员工IDs
     *
     * @param managerEmployeeId 主管的员工ID
     * @param orgId             组织ID
     * @return 被管理的员工ID列表
     */
    List<Long> selectManagedEmployeeIds(@Param("managerEmployeeId") Long managerEmployeeId,
                                        @Param("orgId") Long orgId);

    /**
     * 查询以指定员工ID作为分管主管向下递归的所有员工IDs
     *
     * @param orgId             组织ID
     * @param managerEmployeeId 员工ID
     * @return 员工ID集合
     */
    @InterceptorIgnore(tenantLine = "true")
    Set<Long> getScopeAsChargeLeaderWithSub(@Param("orgId") Long orgId, @Param("managerEmployeeId") Long managerEmployeeId);

    /**
     * 查询以指定员工ID作为直属主管向下递归的所有员工IDs
     *
     * @param orgId             组织ID
     * @param managerEmployeeId 员工ID
     * @return 员工ID集合
     */
    @InterceptorIgnore(tenantLine = "true")
    Set<Long> getScopeAsDirectionLeaderWithSub(@Param("orgId") Long orgId, @Param("managerEmployeeId") Long managerEmployeeId);

    /**
     * 查询以指定员工ID作为直属主管或分管主管向下递归的所有员工IDs
     *
     * @param orgId             组织ID
     * @param managerEmployeeId 员工ID
     * @return 员工ID集合
     */
    @InterceptorIgnore(tenantLine = "true")
    Set<Long> getScopeAsLeaderWithSub(@Param("orgId") Long orgId, @Param("managerEmployeeId") Long managerEmployeeId);

    @InterceptorIgnore(tenantLine = "true")
    void insertOne(HrEmployeeFileDeptPost mainDeptPost);

    @InterceptorIgnore(tenantLine = "true")
    void updateOne(HrEmployeeFileDeptPost mainDeptPost);

    @InterceptorIgnore(tenantLine = "true")
    void updateBatchMain(@Param("employeeIds") List<Long> employeeIds);

}
