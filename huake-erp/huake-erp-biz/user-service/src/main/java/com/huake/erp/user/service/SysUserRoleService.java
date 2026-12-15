package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.user.dao.SysOrganizationMapper;
import com.huake.erp.user.dao.SysRoleMapper;
import com.huake.erp.user.dao.SysUserRoleMapper;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysUserRole;
import com.huake.erp.user.enums.RoleTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 针对表【sys_user_role(用户的和角色关联表)】的数据库操作Service实现
 *
 * @author admin
 * @since 2022-10-31
 */
@Slf4j
@Service
public class SysUserRoleService extends ServiceImpl<SysUserRoleMapper, SysUserRole> {

    @Resource
    private SysRoleMapper sysRoleMapper;
    @Resource
    private SysOrganizationMapper organizationMapper;


    /**
     * 通过角色id查询人员id
     *
     * @param roleIds 角色id
     * @return #{@link SysUserRole}
     */
    public List<SysUserRole> getListByRole(List<Long> roleIds, Long tenantId) {
        return baseMapper.getListRole(roleIds, tenantId);
    }

    /**
     * 查询指定用户当前组织下拥有的角色id
     *
     * @param userId 用户id
     * @return 角色id集合
     */
    @Cacheable(cacheNames = "user:role:list", unless = "#result?.size() == 0")
    public Set<Long> getRoleIdsByUserIdAndOrgId(Long userId, Long orgId) {
        return baseMapper.getRoleIdsByUserId(userId, orgId).stream().map(SysUserRole::getRoleId).collect(Collectors.toSet());
    }

    /**
     * 保存用户角色关联信息
     *
     * @param userId   用户id
     * @param roleIds  角色ids
     * @param tenantId 租户id
     */
    public void saveUserRole(Long userId, List<Long> roleIds, Long tenantId) {
        if (CollUtil.isEmpty(roleIds)) {
            return;
        }
        List<SysRole> sysRoles = sysRoleMapper.selectList(new LambdaQueryWrapper<SysRole>().in(SysRole::getRoleId, roleIds));
        if (CollUtil.isEmpty(sysRoles) || sysRoles.size() != roleIds.size()) {
            throw new ServiceException(AdminErrorCode.HAVE_ROLE_BEEN_DELETED_REFRESH_TRY_AGAIN);
        }
        if (sysRoles.stream().anyMatch(sysRole -> sysRole.getRoleType().equals(RoleTypeEnum.TENANT_SUPER_ROLE.getRoleType()))) {
            throw new ServiceException(AdminErrorCode.ROLES_CANNOT_BE_ASSIGNED_TO_TENANT_ADMIN);
        }
        List<SysRole> generalManagerRoles = sysRoles.stream().filter(r -> Objects.equals(r.getRoleType(), RoleTypeEnum.GENERAL_MANAGER.getRoleType())).toList();
        if (CollUtil.isNotEmpty(generalManagerRoles)) {
            List<SysUserRole> userRoleList = getListByRole(generalManagerRoles.stream().map(SysRole::getRoleId).toList(), tenantId);

            List<SysOrganization> organizations = organizationMapper.selectList(new LambdaQueryWrapper<SysOrganization>()
                    .eq(SysOrganization::getTenantId, tenantId));
            if (CollUtil.isNotEmpty(userRoleList)) {
                Map<Long, String> orgMap = organizations.stream().collect(Collectors.toMap(SysOrganization::getOrgId, SysOrganization::getOrgName));
                Map<Long, SysRole> roleMap = generalManagerRoles.stream().collect(Collectors.toMap(SysRole::getRoleId, Function.identity()));
                Map<Long, List<SysUserRole>> userRoleMap = userRoleList.stream().collect(Collectors.groupingBy(SysUserRole::getRoleId));
                userRoleMap.forEach((k, v) -> {
                    if (CollUtil.isNotEmpty(v) && v.stream().noneMatch(ur -> Objects.equals(ur.getUserId(), userId))) {
                        throw new ServiceException(AdminErrorCode.COMPANY_HAS_ALREADY_EXIST_GENERAL_MANAGER,
                                orgMap.get(roleMap.get(k).getOrgId()));
                    }
                });
            }
        }
        Set<SysUserRole> userRoles = new HashSet<>();
        roleIds.forEach(roleId -> {
            SysUserRole userRole = new SysUserRole();
            userRole.setTenantId(tenantId);
            userRole.setUserId(userId);
            userRole.setRoleId(roleId);
            userRoles.add(userRole);
        });
        baseMapper.insertUserRole(CollUtil.newArrayList(userRoles));
    }

    @Transactional(rollbackFor = Exception.class)
    public void batchInsertUserRole(Long userId, List<Long> roleIds, Long tenantId) {
        if (CollUtil.isEmpty(roleIds)) {
            return;
        }
        List<SysUserRole> userRoles = roleIds.stream().map(roleId -> {
            SysUserRole userRole = new SysUserRole();
            userRole.setTenantId(tenantId);
            userRole.setUserId(userId);
            userRole.setRoleId(roleId);
            return userRole;
        }).collect(Collectors.toList());
        baseMapper.batchInsert(userRoles);
    }

    /**
     * 根据用户id查询用户权限菜单
     *
     * @param orgId  用户所在组织机构id
     * @param userId 用户id
     * @return 用户权限菜单列表
     */
    public List<String> queryUserPermissionMenuByUserId(Long orgId, Long userId) {
        return baseMapper.queryUserPermissionMenuByUserId(orgId, userId);
    }

    /**
     * 根据用户id查询用户角色信息
     *
     * @param userIds 用户id集合
     * @return #{@link SysRole}
     */
    public Set<SysRole> getRoleByUserIds(Set<Long> userIds) {
        return baseMapper.getRoleIdsByUserIds(userIds);
    }

    public boolean isGeneralManager(List<Long> userIds) {
        Long generalManager = baseMapper.isGeneralManager(userIds);
        return generalManager > 0;
    }

    /**
     * 删除用户所属角色
     *
     * @param userIds 用户id
     * @param orgIds  当前组织id
     */
    public void deleteUsersDept(List<Long> userIds, List<Long> orgIds) {
        baseMapper.deleteUsersRole(userIds, orgIds);
    }

    /**
     * 根据角色类型获取用户ID集合
     *
     * @param tenantId 租户ID
     * @param roleType 角色类型
     * @return 用户ID集合
     */
    public Set<Long> getUserIdsByRoleType(Long tenantId, Integer roleType) {
        return baseMapper.getUserIdsByRoleType(tenantId, roleType);
    }
}




