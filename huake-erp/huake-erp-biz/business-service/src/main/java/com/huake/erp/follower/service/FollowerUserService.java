package com.huake.erp.follower.service;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.follower.entity.FollowerConfigUser;
import com.huake.erp.follower.vo.resp.FollowerCheckRespVo;
import com.huake.erp.follower.vo.resp.FollowerConfigRespVo;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 跟单用户相关服务
 *
 * @author system
 * @since 2026-04-10
 */
@Slf4j
@Service
public class FollowerUserService {

    @Resource
    private SysUserService sysUserService;

    @Resource
    private SysDeptService sysDeptService;

    /**
     * 根据用户ID获取用户名
     *
     * @param userId 用户ID
     * @return 用户名
     */
    public String getUserNameById(Long userId) {
        if (userId == null) {
            return null;
        }
        SysUser user = sysUserService.getById(userId);
        return user != null ? user.getRealName() : null;
    }

    /**
     * 根据部门ID获取部门名称
     *
     * @param deptId 部门ID
     * @return 部门名称
     */
    public String getDeptNameById(Long deptId) {
        if (deptId == null) {
            return null;
        }
        SysDept dept = sysDeptService.getById(deptId);
        return dept != null ? dept.getDeptName() : null;
    }

    public List<Long> filterUserEnabled(List<Long> followerUserIds) {
        List<SysUser> users = sysUserService.listByIds(followerUserIds);
        if (CollUtil.isEmpty(users)) {
            return Collections.emptyList();
        }
        List<Long> enableUserIds = users.stream().filter(user -> user.getUserStatus() != null
                && user.getUserStatus() == EnableDisableEnum.ENABLE.getValue()).map(SysUser::getUserId).collect(Collectors.toList());
        return followerUserIds.stream().filter(enableUserIds::contains)
                .collect(Collectors.toList());
    }

    /**
     * 判断用户是否被禁用
     * 用户状态：0-正常(启用)，1-禁用
     *
     * @param userId 用户ID
     * @param orgId  组织ID
     * @return 是否禁用
     */
    public boolean isUserDisabled(Long userId, Long orgId) {
        if (userId == null) {
            return true;
        }
        SysUser user = sysUserService.getById(userId);
        // 用户不存在或状态不为启用(0)则视为禁用
        return user == null
                || (user.getUserStatus() != null && user.getUserStatus() != EnableDisableEnum.ENABLE.getValue());
    }

    /**
     * 判断部门是否被禁用
     * 部门状态：0-启用，1-禁用
     *
     * @param deptId 部门ID
     * @param orgId  组织ID
     * @return 是否禁用
     */
    public boolean isDeptDisabled(Long deptId, Long orgId) {
        if (deptId == null) {
            return true;
        }
        SysDept dept = sysDeptService.getById(deptId);
        // 部门不存在或状态为禁用(1)则视为禁用
        return dept == null
                || (dept.getDeptStatus() != null && dept.getDeptStatus() == EnableDisableEnum.DISABLE.getValue());
    }

    /**
     * 获取禁用的用户列表（批量查询优化）
     *
     * @param userIds 用户ID列表
     * @param orgId   组织ID
     * @return 禁用用户Map (userId -> DisabledInfoVo)
     */
    public Map<Long, FollowerCheckRespVo.DisabledInfoVo> getDisabledUsers(List<Long> userIds, Long orgId) {
        Map<Long, FollowerCheckRespVo.DisabledInfoVo> result = new HashMap<>();
        if (CollUtil.isEmpty(userIds)) {
            return result;
        }

        Map<Long, SysUser> userMap = batchQueryUsers(userIds);
        for (Long userId : userIds) {
            SysUser user = userMap.get(userId);
            if (user == null || (user.getUserStatus() != null && user.getUserStatus() != EnableDisableEnum.ENABLE.getValue())) {
                FollowerCheckRespVo.DisabledInfoVo vo = new FollowerCheckRespVo.DisabledInfoVo();
                vo.setId(userId);
                vo.setName(user != null ? user.getRealName() : "未知用户");
                result.put(userId, vo);
            }
        }

        return result;
    }

    /**
     * 获取禁用的部门列表（批量查询优化）
     *
     * @param deptIds 部门ID列表
     * @param orgId   组织ID
     * @return 禁用部门Map (deptId -> DisabledInfoVo)
     */
    public Map<Long, FollowerCheckRespVo.DisabledInfoVo> getDisabledDepts(List<Long> deptIds, Long orgId) {
        Map<Long, FollowerCheckRespVo.DisabledInfoVo> result = new HashMap<>();
        if (CollUtil.isEmpty(deptIds)) {
            return result;
        }

        Map<Long, SysDept> deptMap = batchQueryDepts(deptIds);
        for (Long deptId : deptIds) {
            SysDept dept = deptMap.get(deptId);
            if (dept == null || (dept.getDeptStatus() != null && dept.getDeptStatus() == EnableDisableEnum.DISABLE.getValue())) {
                FollowerCheckRespVo.DisabledInfoVo vo = new FollowerCheckRespVo.DisabledInfoVo();
                vo.setId(deptId);
                vo.setName(dept != null ? dept.getDeptName() : "未知部门");
                result.put(deptId, vo);
            }
        }

        return result;
    }

    /**
     * 转换为用户响应VO列表（批量查询优化）
     *
     * @param userList 用户配置列表
     * @param orgId    组织ID
     * @return 响应VO列表
     */
    public List<FollowerConfigRespVo.FollowerUserRespVo> convertToUserRespList(List<FollowerConfigUser> userList, Long orgId) {
        if (CollUtil.isEmpty(userList)) {
            return new ArrayList<>();
        }

        List<Long> userIds = userList.stream().map(FollowerConfigUser::getUserId).collect(Collectors.toList());
        Map<Long, SysUser> userMap = batchQueryUsers(userIds);

        return userList.stream().map(u -> {
            FollowerConfigRespVo.FollowerUserRespVo vo = new FollowerConfigRespVo.FollowerUserRespVo();
            vo.setUserId(u.getUserId());
            vo.setSortOrder(u.getSortOrder());

            SysUser user = userMap.get(u.getUserId());
            if (user != null) {
                vo.setUserName(user.getRealName());
                vo.setDisabled(user.getUserStatus() != null && user.getUserStatus() != EnableDisableEnum.ENABLE.getValue());
            } else {
                vo.setUserName("未知用户");
                vo.setDisabled(true);
            }

            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 根据ID列表转换为用户响应VO列表（批量查询优化）
     *
     * @param userIds 用户ID列表
     * @param orgId   组织ID
     * @return 响应VO列表
     */
    public List<FollowerConfigRespVo.FollowerUserRespVo> convertToUserRespListByIds(List<Long> userIds, Long orgId) {
        if (CollUtil.isEmpty(userIds)) {
            return new ArrayList<>();
        }

        Map<Long, SysUser> userMap = batchQueryUsers(userIds);

        return userIds.stream().map(userId -> {
            FollowerConfigRespVo.FollowerUserRespVo vo = new FollowerConfigRespVo.FollowerUserRespVo();
            vo.setUserId(userId);

            SysUser user = userMap.get(userId);
            if (user != null) {
                vo.setUserName(user.getRealName());
                vo.setDisabled(user.getUserStatus() != null && user.getUserStatus() != EnableDisableEnum.ENABLE.getValue());
            } else {
                vo.setUserName("未知用户");
                vo.setDisabled(true);
            }

            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 转换为被分配对象响应VO列表（批量查询优化）
     *
     * @param targetIds  对象ID列表
     * @param targetType 对象类型(1-人员, 2-部门)
     * @param orgId      组织ID
     * @return 响应VO列表
     */
    public List<FollowerConfigRespVo.TargetRespVo> convertToTargetRespList(List<Long> targetIds, Integer targetType, Long orgId) {
        if (CollUtil.isEmpty(targetIds)) {
            return new ArrayList<>();
        }

        if (targetType != null && targetType == 1) {
            // 人员 - 批量查询
            Map<Long, SysUser> userMap = batchQueryUsers(targetIds);
            return targetIds.stream().map(id -> {
                FollowerConfigRespVo.TargetRespVo vo = new FollowerConfigRespVo.TargetRespVo();
                vo.setId(id);
                SysUser user = userMap.get(id);
                if (user != null) {
                    vo.setName(user.getRealName());
                    vo.setDisabled(user.getUserStatus() != null && user.getUserStatus() != EnableDisableEnum.ENABLE.getValue());
                } else {
                    vo.setName("未知用户");
                    vo.setDisabled(true);
                }
                return vo;
            }).collect(Collectors.toList());
        } else {
            // 部门 - 批量查询
            Map<Long, SysDept> deptMap = batchQueryDepts(targetIds);
            return targetIds.stream().map(id -> {
                FollowerConfigRespVo.TargetRespVo vo = new FollowerConfigRespVo.TargetRespVo();
                vo.setId(id);
                SysDept dept = deptMap.get(id);
                if (dept != null) {
                    vo.setName(dept.getDeptName());
                    vo.setDisabled(dept.getDeptStatus() != null && dept.getDeptStatus() == EnableDisableEnum.DISABLE.getValue());
                } else {
                    vo.setName("未知部门");
                    vo.setDisabled(true);
                }
                return vo;
            }).collect(Collectors.toList());
        }
    }

    // ===================== 批量查询工具方法 =====================

    /**
     * 批量查询用户，返回 userId -> SysUser 的 Map
     *
     * @param userIds 用户ID列表
     * @return 用户Map
     */
    private Map<Long, SysUser> batchQueryUsers(List<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return Collections.emptyMap();
        }
        // 去重后批量查询
        Set<Long> uniqueIds = userIds.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        if (uniqueIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<SysUser> users = sysUserService.listByIds(uniqueIds);
        return users.stream().collect(Collectors.toMap(SysUser::getUserId, Function.identity(), (a, b) -> a));
    }

    /**
     * 批量查询部门，返回 deptId -> SysDept 的 Map
     *
     * @param deptIds 部门ID列表
     * @return 部门Map
     */
    private Map<Long, SysDept> batchQueryDepts(List<Long> deptIds) {
        if (CollUtil.isEmpty(deptIds)) {
            return Collections.emptyMap();
        }
        Set<Long> uniqueIds = deptIds.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        if (uniqueIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<SysDept> depts = sysDeptService.listByIds(uniqueIds);
        return depts.stream().collect(Collectors.toMap(SysDept::getDeptId, Function.identity(), (a, b) -> a));
    }
}
