package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysRoleEditField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 租户：菜单-字段编辑权限配置表，在该表配置的字段为允许编辑的字段
 *
 * @author wangkai
 * @since 2023-06-28
 */
@Mapper
public interface SysRoleEditFieldMapper extends BaseMapper<SysRoleEditField> {

    /**
     * 删除角色的字段编辑权限配置
     *
     * @param roleIdList 角色ID
     * @return 字段编辑权限配置
     */
    @InterceptorIgnore(tenantLine = "true")
    int deleteByRoles(@Param("roleIdList") List<Long> roleIdList);
}

