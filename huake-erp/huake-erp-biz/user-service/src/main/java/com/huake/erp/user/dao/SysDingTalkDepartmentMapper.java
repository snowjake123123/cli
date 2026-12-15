package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.user.entity.SysDingTalkDepartment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 钉钉部门快照表 Mapper
 *
 * @author lwk
 * @since 2026-07-22
 */
@Mapper
public interface SysDingTalkDepartmentMapper extends BaseMapper<SysDingTalkDepartment> {

    @InterceptorIgnore(tenantLine = "true")
    int batchUpsert(@Param("items") List<SysDingTalkDepartment> items);

    @InterceptorIgnore(tenantLine = "true")
    List<SysDingTalkDepartment> selectByScope(@Param("tenantId") Long tenantId,
                                              @Param("orgId") Long orgId,
                                              @Param("dingOrgId") Long dingOrgId);

    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectMissingIds(@Param("tenantId") Long tenantId,
                                @Param("orgId") Long orgId,
                                @Param("dingOrgId") Long dingOrgId,
                                @Param("dingDeptIds") List<Long> dingDeptIds);

    @InterceptorIgnore(tenantLine = "true")
    int deleteByIdsInScope(@Param("tenantId") Long tenantId,
                           @Param("orgId") Long orgId,
                           @Param("dingOrgId") Long dingOrgId,
                           @Param("ids") List<Long> ids);

    @InterceptorIgnore(tenantLine = "true")
    int deleteAllByOrg(@Param("tenantId") Long tenantId,
                       @Param("orgId") Long orgId,
                       @Param("dingOrgId") Long dingOrgId);
}
