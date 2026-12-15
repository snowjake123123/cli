package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.user.entity.SysBuildInRoleMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 内置角色和菜单关联表(SysBuildInRoleMenu)表数据库访问层
 *
 * @author sunxk
 * @since 2023-11-09
 */
@Mapper
public interface SysBuildInRoleMenuMapper extends BaseMapper<SysBuildInRoleMenu> {


    /**
     * 通过内置角色id查询菜单id
     *
     * @param roleId 内置角色id
     * @return 菜单id
     */
    List<Long> getMenuIdByBuildInRoleId(@Param("roleId") Long roleId);

    List<Long> getUnSelectedSystemShowMenus(@Param("menuIds") List<Long> menuIds, @Param("roleId") Long fromId);
}

