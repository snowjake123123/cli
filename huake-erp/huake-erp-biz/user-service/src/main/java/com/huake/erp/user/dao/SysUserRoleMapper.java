package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserRole;
import com.huake.erp.user.vo.resp.SysUserRoleVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 针对表【sys_user_role(用户的和角色关联表)】的数据库操作Mapper
 *
 * @author admin
 * @since 2022-10-31
 */
@Mapper
public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {

    /**
     * 删除用户与角色关联
     *
     * @param userId 用户id
     * @param orgIds 组织ids
     * @return int
     */
    int deleteUserRole(@Param("userId") Long userId, @Param("orgIds") List<Long> orgIds);

    /**
     * 删除用户与角色关联
     *
     * @param userIds 用户id
     * @param orgIds  组织ids
     */
    void deleteUsersRole(@Param("userIds") List<Long> userIds, @Param("orgIds") List<Long> orgIds);


    /**
     * 新增用户与角色关联
     *
     * @param userRoles 用户角色
     * @return obj
     */
    int insertUserRole(@Param("list") List<SysUserRole> userRoles);

    @InterceptorIgnore(tenantLine = "true")
    int batchInsert(@Param("list") List<SysUserRole> userRoles);

    /**
     * 通过角色id查询人员id
     *
     * @param roleIds 角色id
     * @return #{@link SysUserRole}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUserRole> getListRole(@Param("roleIds") List<Long> roleIds, @Param("tenantId") Long tenantId);

    /**
     * 根据 entity 条件，查询全部记录
     *
     * @param queryWrapper 实体对象封装操作类（可以为 null）
     */
    @InterceptorIgnore(tenantLine = "true")
    @Override
    List<SysUserRole> selectList(@Param(Constants.WRAPPER) Wrapper<SysUserRole> queryWrapper);

    /**
     * 通过人员id查询角色id
     *
     * @param userId 人员id
     * @param orgId  组织id
     * @return #{@link SysUserRole}
     */
    List<SysUserRole> getRoleIdsByUserId(@Param("userId") Long userId, @Param("orgId") Long orgId);

    /**
     * 通过人员id查询角色id
     *
     * @param userIds 人员id
     * @return #{@link SysUserRole}
     */
    Set<SysRole> getRoleIdsByUserIds(@Param("userIds") Set<Long> userIds);

    /**
     * 查询用户权限标识
     *
     * @param orgId  组织id
     * @param userId 用户id
     * @return 用户权限
     */
    List<String> queryUserPermissionMenuByUserId(@Param("orgId") Long orgId, @Param("userId") Long userId);

    /**
     * 批量查询用户角色信息
     *
     * @param userIds 用户id集合
     * @return 角色信息
     */
    List<SysUserRoleVo> getUserRoleByUserIds(@Param("userIds") Set<Long> userIds);

    Long isGeneralManager(@Param("userIds") List<Long> userIds);

    Long selectEnableUserCount(@Param("roleIds") List<Long> roleIds);

    List<SysUser> getUsersByRoleIds(@Param("roleIds") List<Long> idList);

    /**
     * 根据角色类型获取用户ID集合
     *
     * @param tenantId 租户ID
     * @param roleType 角色类型
     * @return 用户ID集合
     */
    @InterceptorIgnore(tenantLine = "true")
    Set<Long> getUserIdsByRoleType(@Param("tenantId") Long tenantId, @Param("roleType") Integer roleType);
}




