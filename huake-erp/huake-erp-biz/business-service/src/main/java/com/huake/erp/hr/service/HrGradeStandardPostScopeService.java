package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysPostService;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 岗位范围确定服务
 * 根据用户数据权限确定可见的岗位ID集合
 *
 * @author lwk
 * @since 2026-06-18
 */
@Slf4j
@Service
public class HrGradeStandardPostScopeService {

    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;
    @Resource
    private SysPostService sysPostService;

    /**
     * 根据当前用户数据权限确定可见的岗位ID集合
     * 流程：用户角色权限 → 确定人员范围 → 确定岗位范围
     *
     * @param user 当前登录用户
     * @return 岗位ID集合，null表示全部可见
     */
    public List<Long> getVisiblePostIds(SecurityUserInfo user, String menuKey) {
        // 总经理直接返回null（表示全部可见）
        if (user.isOrgGeneralManager()) {
            return null;
        }

        // 1. 获取当前用户数据权限范围内的用户ID集合
        Set<Long> authScopeUserIds = roleDataPermissionService.getCurrentUserAuthScopeUser(user, menuKey);

        // 包含0表示全部权限
        if (CollUtil.contains(authScopeUserIds, 0L)) {
            return null;
        }

        if (CollUtil.isEmpty(authScopeUserIds)) {
            return new ArrayList<>();
        }

        // 2. 根据用户ID集合查询关联的岗位集合
        List<Long> postIds = sysPostService.getPostIdByUserIds(new ArrayList<>(authScopeUserIds));
        if (CollUtil.isEmpty(postIds)) {
            return new ArrayList<>();
        }
        return postIds;
    }

}
