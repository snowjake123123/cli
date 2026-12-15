package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.vo.req.StatisticCommonReqVo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.vo.resp.SysUserListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 用户数据权限范围
 *
 * @author xiaokang
 * @since 2023-12-13
 */
@Mapper
public interface SysUserScopeMapper extends BaseMapper<SysUser> {


    /**
     * 查询指定用户在当前组织下作为分属主管的所有下属的userIds
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 用户ID集合
     */
    @InterceptorIgnore(tenantLine = "true")
    Set<Long> getScopeAsChargeLeaderWithSub(@Param("orgId") Long orgId, @Param("userId") Long userId);

    /**
     * 查询指定用户在当前组织下作为直属主管的所有下属的userIds
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 用户ID集合
     */
    @InterceptorIgnore(tenantLine = "true")
    Set<Long> getScopeAsDirectionLeaderWithSub(@Param("orgId") Long orgId, @Param("userId") Long userId);

    /**
     * 查询指定用户在当前组织下作为直属主管 + 分属主管的所有下属的userIds
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 用户ID集合
     */
    @InterceptorIgnore(tenantLine = "true")
    Set<Long> getScopeAsLeaderWithSub(@Param("orgId") Long orgId, @Param("userId") Long userId);

    /**
     * 查询指定用户在当前组织下作为部门主管（部门负责人）的所有下属的userIds
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 用户ID集合
     */
    Set<Long> getScopeAsDeptLeader(@Param("orgId") Long orgId, @Param("userId") Long userId);


    /**
     * 查询指定用户在当前组织下作为部门主管（部门负责人）并且包含主管部门的子部门在内的所有下属的userIds
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 用户ID集合
     */
    @InterceptorIgnore(tenantLine = "true")
    Set<Long> getUserScopeAsDeptLeaderAndSubDept(@Param("orgId") Long orgId, @Param("userId") Long userId);


    /**
     * 查询指定用户在当前组织下 所在部门以及下属部门的所有人员的userIds
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 用户ID集合
     */
    @InterceptorIgnore(tenantLine = "true")
    Set<Long> getDeptAndSubDeptUserIds(@Param("orgId") Long orgId, @Param("userId") Long userId);

    /**
     * 查询指定用户在当前组织下 全部下属员工的userIds
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 用户ID集合
     */
    @InterceptorIgnore(tenantLine = "true")
    Set<Long> getScopeAllWithSub(@Param("orgId") Long orgId, @Param("userId") Long userId);


    /**
     * 查询用户列表
     *
     * @param condition 查询条件
     * @return #{@link SysUserVo}
     */
    List<SysUserListVo> getUserScopeByCondition(@Param("condition") StatisticCommonReqVo condition);

}




