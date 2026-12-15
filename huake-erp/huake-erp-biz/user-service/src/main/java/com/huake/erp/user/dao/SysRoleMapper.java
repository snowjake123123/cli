package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.GroupCountVo;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.vo.req.SysRoleReqVo;
import com.huake.erp.user.vo.resp.SysRoleVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 针对表【sys_role(角色信息表)】的数据库操作Mapper
 *
 * @author admin
 * @since 2022-10-31
 */
@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

    /**
     * 查询角色列表 不查询超级管理员和租户管理员
     *
     * @param roleReqVo 查询条件
     * @return #{@link SysRoleVo}
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<SysRoleVo> pageRole(@Param("req") SysRoleReqVo roleReqVo, Page<SysRole> page);

    Page<Long> pageRoleIds(@Param("req") SysRoleReqVo req, Page<SysRole> page);

    List<SysRoleVo> listRoleByIds(@Param("roleIds") List<Long> roleIds);

    /**
     * 查询角色详情
     *
     * @param roleId 角色id
     * @return int
     */
    @InterceptorIgnore(tenantLine = "true")
    SysRoleVo getDetail(@Param("roleId") Long roleId);

    /**
     * 查询角色详情
     *
     * @param roleIdList 角色id
     * @return int
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysRoleVo> getRoleList(@Param("roleIdList") List<Long> roleIdList);


    Integer updateRoleStatus(@Param("roleIds") List<Long> idList);

    int enableOrDisable(@Param("roleIds") List<Long> idList, @Param("status") Integer status);

    /**
     * 根据组织查询超级管理员角色
     *
     * @param orgId 组织id
     * @return 超级管理员角色
     */
    @InterceptorIgnore(tenantLine = "true")
    SysRole getSuperRole(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId, @Param("roleType") Integer roleType);


    /**
     * 查询当前用户组织的未删除且启用的角色列表
     *
     * @param orgId  组织机构id
     * @param pageVo
     * @return SysRole 数据集
     */
    List<SysRole> queryRoleByCurOrgId(@Param("orgId") Long orgId, @Param("role") SysRoleReqVo pageVo);


    /**
     * 查询角色下用户数量
     *
     * @param roleIds 角色id
     * @return #{@link List<GroupCountVo>}
     */
    List<GroupCountVo> userCount(@Param("roleIds") List<Long> roleIds);

    /**
     * 根据角色id查询部门信息
     *
     * @param roleIds 角色id
     * @return #{@link List<SysRoleVo>}
     */
    List<SysRoleVo> getDeptByRoleIds(@Param("roleIds") Set<Long> roleIds);

    @InterceptorIgnore(tenantLine = "true")
    int batchInsertRole(@Param("roleList") List<SysRole> roleList);

    @InterceptorIgnore(tenantLine = "true")
    SysRole getRoleByCode(@Param("roleCode") String roleCode, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    List<SysRole> getAllRoleByIds(@Param("roleIds") List<Long> roleIds);
}




