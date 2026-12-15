package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.user.entity.SysBuildInRole;
import com.huake.erp.user.entity.SysBuildInRoleDept;
import com.huake.erp.user.entity.SysRoleDept;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 内置角色信息表(SysBuildInRole)表数据库访问层
 *
 * @author sunxk
 * @since 2023-11-09
 */
@Mapper
public interface SysBuildInRoleMapper extends BaseMapper<SysBuildInRole> {


    /**
     * 查询全部内置角色
     *
     * @return #{@link SysBuildInRole}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysBuildInRole> getAllBuildInRole();


    @InterceptorIgnore(tenantLine = "true")
    List<SysBuildInRoleDept> getRelationsByRoleIds(@Param("roleIds") List<Long> roleIds);


    int insertOrgSysRoleDept(@Param("list") List<SysRoleDept> roleList);

    /**
     * 查询全部内置角色
     *
     * @return #{@link SysBuildInRole}
     */
    @InterceptorIgnore(tenantLine = "true")
    SysBuildInRole getBuildInRoleByCode(@Param("roleCode") String roleCode);
}

