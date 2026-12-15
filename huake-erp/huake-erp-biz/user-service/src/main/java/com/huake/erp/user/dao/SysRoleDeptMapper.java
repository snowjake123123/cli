package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysRoleDept;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 角色-部门-关联表
 *
 * @author xiaokang
 * @since 2024-10-12
 */
@Mapper
public interface SysRoleDeptMapper extends BaseMapper<SysRoleDept> {

    /**
     * 添加角色-部门之间的关系
     *
     * @param roleDeptList 角色-部门集合对象
     * @return 是否成功
     */
    int insertRoleDept(@Param("list") List<SysRoleDept> roleDeptList);

    /**
     * 删除角色和部门的关联
     *
     * @param roleIds 角色ids
     * @return 是否成功
     */
    int deleteRoleDept(@Param("roleIds") List<Long> roleIds);


    /**
     * 根据角色ids获取部门
     *
     * @param roleIds 角色ids
     * @return 部门集合
     */
    Set<SysDept> getDeptByRoleIds(@Param("roleIds") Set<Long> roleIds);

    /**
     * 根据部门ids获取岗位
     *
     * @param deptIds 部门ids
     * @return 部门集合
     */
    Set<SysDept> getDeptByDeptIds(@Param("deptIds") Set<Long> deptIds);


    List<SysRole> getRoleByDeptIds(@Param("idList") List<Long> idList);
}
