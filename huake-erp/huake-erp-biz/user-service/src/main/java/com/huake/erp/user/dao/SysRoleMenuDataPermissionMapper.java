package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.user.entity.SysRoleMenuDataPermission;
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
public interface SysRoleMenuDataPermissionMapper extends BaseMapper<SysRoleMenuDataPermission> {

    @InterceptorIgnore(tenantLine = "true")
    List<SysRoleMenuDataPermission> listAllByRoleId(@Param("roleId") Long roleId);

    @InterceptorIgnore(tenantLine = "true")
    int deleteByRole(@Param("roleId") Long roleId);

    @InterceptorIgnore(tenantLine = "true")
    SysRoleMenuDataPermission getByRoleIdAndMenuId(@Param("roleId") Long roleId, @Param("menuId") Long menuId);

}

