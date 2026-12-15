package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.vo.req.SysUserReqVo;
import com.huake.erp.user.vo.resp.SysUserLeaderRespVo;
import com.huake.erp.user.vo.resp.SysUserOrgDetailVo;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 用户组织关联表(SysUserOrgVo)表数据库访问层
 *
 * @author sunxk
 * @since 2022-12-27
 */
@Mapper
public interface SysUserOrgMapper {


    /**
     * 批量查询人员组织结构信息
     *
     * @param userIds 用户id集合
     * @param orgId   组织id
     * @return SysUserOrgRespVo
     */
    List<SysUserOrgDetailVo> getUserOrgByUserIds(@Param("userIds") Set<Long> userIds, @Param("orgId") Long orgId);


    /**
     * 查询当前组织下所有用户的直属主管
     *
     * @param orgId 组织id
     * @return 列表页面直属主管信息
     */
    @MapKey(value = "immediate_leader")
    List<Map<Long, String>> listImmediateLeader(@Param("user") SysUserReqVo userReqVo);


    /**
     * 获取指定用户在指定组织的直属上级
     *
     * @param orgId  组织Id
     * @param userId 用户ID
     * @return #{@link SysUser}
     */
    @InterceptorIgnore(tenantLine = "true")
    SysUser getUserImmediateLeader(@Param("userId") Long userId, @Param("orgId") Long orgId);

    /**
     * 获取指定用户在指定组织的直属上级
     *
     * @param orgId   组织Id
     * @param userIds 用户ID
     * @return #{@link SysUser}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUser> getUserImmediateLeaders(@Param("userIds") List<Long> userIds, @Param("orgId") Long orgId);


    /**
     * 获取指定用户在指定组织的分管领导
     *
     * @param orgId  组织Id
     * @param userId 用户ID
     * @return #{@link SysUser}
     */
    @InterceptorIgnore(tenantLine = "true")
    SysUser getUserBranchLeader(@Param("userId") Long userId, @Param("orgId") Long orgId);

    /**
     * 获取指定用户在指定组织的分管领导
     *
     * @param orgId   组织Id
     * @param userIds 用户ID
     * @return #{@link SysUser}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUser> getUserBranchLeaders(@Param("userIds") List<Long> userIds, @Param("orgId") Long orgId);


    @InterceptorIgnore(tenantLine = "true")
    List<SysUserLeaderRespVo> getUserImmediateLeaderResp(@Param("userIds") List<Long> userIds, @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    List<SysUserLeaderRespVo> selectUserBranchLeaderResp(@Param("userIds") List<Long> userIds, @Param("orgId") Long orgId);

    List<UserIdName> listBranchLeader(@Param("user") SysUserReqVo userReqVo);
}

