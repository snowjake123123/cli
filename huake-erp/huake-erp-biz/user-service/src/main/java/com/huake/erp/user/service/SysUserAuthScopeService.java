package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.crm.vo.req.StatisticCommonReqVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.DataScopeEnum;
import com.huake.erp.model.base.msg.UserErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysUserScopeMapper;
import com.huake.erp.user.vo.resp.SysUserListVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 用户授权范围服务
 *
 * @author xiaokang
 * @since 2023-12-11
 */
@Service
public class SysUserAuthScopeService {

    @Resource
    private SysRoleDataPermissionService rolePermissionService;

    @Resource
    private SysUserScopeMapper userScopeMapper;


    /**
     * 查询指定用户在当前组织下作为分属主管的所有下属的userIds
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 用户ID集合
     */
    public Set<Long> getScopeAsChargeLeaderWithSub(Long orgId, Long userId) {
        return userScopeMapper.getScopeAsChargeLeaderWithSub(orgId, userId);
    }


    /**
     * 查询指定用户在当前组织下作为直属主管的所有下属的userIds
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 用户ID集合
     */
    public Set<Long> getScopeAsDirectionLeaderWithSub(Long orgId, Long userId) {
        return userScopeMapper.getScopeAsDirectionLeaderWithSub(orgId, userId);
    }


    /**
     * 查询指定用户在当前组织下作为直属主管 + 分属主管的所有下属的userIds
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 用户ID集合
     */
    public Set<Long> getScopeAsLeaderWithSub(Long orgId, Long userId) {
        return userScopeMapper.getScopeAsLeaderWithSub(orgId, userId);
    }


    /**
     * 查询指定用户在当前组织下作为部门主管（部门负责人）的所有下属的userIds
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 用户ID集合
     */
    public Set<Long> getScopeAsDeptLeader(Long orgId, Long userId) {
        return userScopeMapper.getScopeAsDeptLeader(orgId, userId);
    }


    /**
     * 查询指定用户在当前组织下作为部门主管（部门负责人）并且包含主管部门的子部门在内的所有下属的userIds
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 用户ID集合
     */
    public Set<Long> getUserScopeAsDeptLeaderAndSubDept(Long orgId, Long userId) {
        return userScopeMapper.getUserScopeAsDeptLeaderAndSubDept(orgId, userId);
    }


    /**
     * 查询指定用户在当前组织下 所在部门以及下属部门的所有人员的userIds
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 用户ID集合
     */
    public Set<Long> getDeptAndSubDeptUserIds(Long orgId, Long userId) {
        return userScopeMapper.getDeptAndSubDeptUserIds(orgId, userId);
    }


    /**
     * 查询全部下属员工所有人员的userIds
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 用户ID集合
     */
    public Set<Long> getScopeAllWithSub(Long orgId, Long userId) {
        return userScopeMapper.getScopeAllWithSub(orgId, userId);
    }


    /**
     * 在当前用户的数据权限范围内的二次过滤后用户ids
     *
     * @param user    当前用户信息
     * @param request 统计请求信息
     * @return 权限范围内的用户id列表
     */
    public List<Long> getAuthScopeUserIdsByCondition(SecurityUserInfo user, StatisticCommonReqVo request) {
        List<SysUserListVo> listVos = getAuthScopeUserByCondition(user, request);
        return listVos.stream().map(SysUserListVo::getUserId).toList();
    }


    /**
     * 在当前用户的数据权限范围内的二次过滤后用户ids
     *
     * @param user    当前用户信息
     * @param request 统计请求信息
     * @return 权限范围内的用户id列表
     */
    public List<SysUserListVo> getAuthScopeUserByCondition(SecurityUserInfo user, StatisticCommonReqVo request) {
        if (ObjectUtil.hasNull(request, request.getDataScopeType())
                || (request.getDataScopeType() == NumberConstants.TWO && CollUtil.isEmpty(request.getDeptIds()))
                || (request.getDataScopeType() == NumberConstants.THREE && CollUtil.isEmpty(request.getUserIds()))
        ) {
            throw new ServiceException(UserErrorCode.USER_SCOPE_QUERY_PARAMETER_INCORRECT);
        }
        // 1、组装查询条件
        request.setOrgId(user.getOrgId());
        if (DataScopeEnum.SELF.getKey().equals(request.getDataScopeType())) {
            request.setUserId(user.getUserId());
        } else if (DataScopeEnum.ALL.getKey().equals(request.getDataScopeType())) {
            // 查询该用户授权范围内所有人员ID
            request.setUserIds(rolePermissionService.getCurrentUserAuthScopeUserIds(user));
        } else if (request.getDataScopeType() == NumberConstants.TWO) {
            request.setUserIds(rolePermissionService.getCurrentUserAuthScopeUserIds(user));
            request.setDeptIds(request.getDeptIds());
        } else if (request.getDataScopeType() == NumberConstants.THREE) {
            request.setUserIds(request.getUserIds());
        }

        // 结束时间设置
        if (Objects.nonNull(request.getEndDate())) {
            request.setEndDate(DateUtil.endOfDay(request.getEndDate()));
        }
        // 2、按条件查询
        return userScopeMapper.getUserScopeByCondition(request);
    }


}
