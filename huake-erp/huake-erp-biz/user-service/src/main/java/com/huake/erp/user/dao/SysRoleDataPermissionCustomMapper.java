package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.user.entity.SysRoleDataPermissionCustom;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色菜单数据权限自定义关系表(SysRoleDataPermissionCustom)表数据库访问层
 *
 * @author sunxk
 * @since 2023-07-03
 */
@Mapper
public interface SysRoleDataPermissionCustomMapper extends BaseMapper<SysRoleDataPermissionCustom> {

}

