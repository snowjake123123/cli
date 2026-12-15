package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.user.entity.SysRoleDataPermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 角色菜单数据权限关系表(SysRoleDataPermission)表数据库访问层
 *
 * @author sunxk
 * @since 2023-07-03
 */
@Mapper
public interface SysRoleDataPermissionMapper extends BaseMapper<SysRoleDataPermission> {

    @InterceptorIgnore(tenantLine = "true")
    int batchInsert(@Param("list") List<SysRoleDataPermission> list);

    @InterceptorIgnore(tenantLine = "true")
    List<SysRoleDataPermission> listAllByRole(@Param("roleId") Long roleId);

    @InterceptorIgnore(tenantLine = "true")
    int deleteByRole(@Param("roleId") Long roleId);

    @InterceptorIgnore(tenantLine = "true")
    int deleteByRoles(@Param("roleIdList") List<Long> roleIdList);

    @InterceptorIgnore(tenantLine = "true")
    List<SysRoleDataPermission> getRolePermissionByRoleIdsAndMenuId(@Param("roleIds") List<Long> roleIds, @Param("menuId") Long menuId);

}

