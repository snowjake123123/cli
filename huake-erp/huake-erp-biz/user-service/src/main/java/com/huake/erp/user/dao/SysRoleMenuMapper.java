package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.user.entity.SysRoleMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * 角色菜单关系
 *
 * @author admin
 * @since 2022-10-31 13:36:21
 */
@Mapper
public interface SysRoleMenuMapper extends BaseMapper<SysRoleMenu> {
    /**
     * 批量新增角色菜单关联
     *
     * @param roleMenuList 角色菜单列表
     * @return count
     */
    @InterceptorIgnore(tenantLine = "true")
    int batchSaveRoleMenu(@Param("roleMenus") Collection<SysRoleMenu> roleMenuList);
    /**
     * 批量新增角色菜单关联
     *
     * @param roleMenuList 角色菜单列表
     * @return count
     */
    int batchInsertRoleMenu(@Param("roleMenus") Collection<SysRoleMenu> roleMenuList);

    /**
     * 批量删除角色菜单关联
     *
     * @param roleId 角色ID
     * @return count
     */
    int deleteByRoleIds(@Param("roleIds") List<Long> roleId);

    /**
     * 查询角色拥有的菜单ID
     *
     * @param roleId 角色ID
     * @return 菜单ID
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> getByRoleId(@Param("roleId") Long roleId);

    /**
     * 批量查询角色拥有的菜单ID
     *
     * @param roleIdList 角色ID
     * @return 菜单ID
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> getMenuIdsByRoleIds(@Param("roleIdList") Collection<Long> roleIdList);

    Set<Long> getMenusByPvId(@Param("pvId") Long pvId);

    /**
     * 判断权限是否存在
     *
     * @param tenantId   租户id
     * @param permission 权限
     * @return true:存在
     */
    boolean existsPermission(@Param("tenantId") Long tenantId, @Param("permission") String permission);

    @InterceptorIgnore(tenantLine = "true")
    List<Long> getUnSelectedSystemShowMenus(@Param("roleId") Long roleId);
}




