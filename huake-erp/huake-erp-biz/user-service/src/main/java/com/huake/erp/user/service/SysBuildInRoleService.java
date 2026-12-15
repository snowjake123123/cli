package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.DataScopeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.dao.SysBuildInRoleMapper;
import com.huake.erp.user.dao.SysBuildInRoleMenuMapper;
import com.huake.erp.user.entity.SysBuildInRole;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysRoleDataPermission;
import com.huake.erp.user.entity.SysRoleMenu;
import com.huake.erp.user.enums.EmployeesNumEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 内置角色信息表(SysBuildInRole)表服务实现类
 *
 * @author sunxk
 * @since 2023-11-09
 */
@Slf4j
@Service
public class SysBuildInRoleService extends ServiceImpl<SysBuildInRoleMapper, SysBuildInRole> {

    @Resource
    private SysBuildInRoleMapper buildInRoleMapper;
    @Resource
    private SysBuildInRoleMenuMapper buildInRoleMenuMapper;
    @Resource
    private SysOrganizationService sysOrganizationService;
    @Resource
    private SysBuildInRoleService buildInRoleService;
    @Resource
    private SysRoleService sysRoleService;
    @Resource
    private SysRoleMenuService sysRoleMenuService;
    @Resource
    private SysRoleDataPermissionService sysRoleDataPermissionService;

    private static final String ORDINARY_EMPLOYEES_ROLE_CODE = "ORDINARY_EMPLOYEES";
    private static final String TRIAL_DEFAULT_ROLE_CODE = "TRIAL_DEFAULT";

    /**
     * 查询角色拥有的菜单ID
     *
     * @param roleId 角色ID
     * @return 菜单id
     */
    public List<Long> getMenuIdByBuildInRoleId(Long roleId) {
        return buildInRoleMenuMapper.getMenuIdByBuildInRoleId(roleId);
    }


    /**
     * 查询全部内置角色
     */
    public BaseResult<List<SysBuildInRole>> getAllBuildInRole() {
        return BaseResult.ofSuccess(buildInRoleMapper.getAllBuildInRole());
    }


    /**
     * 通过角色编码查询角色
     *
     * @param roleCode 角色编码
     * @return 角色对象
     */
    public SysBuildInRole getBuildInRoleByCode(String roleCode) {
        return buildInRoleMapper.getBuildInRoleByCode(roleCode);
    }

    @Transactional(rollbackFor = Exception.class)
    public void initRegisterDefaultOrgRoleAndPermission(Long reqOrgId, Long reqTenantId) {
        Map<Long, Long> allOrganizationMap = new HashMap<>();
        if (Objects.nonNull(reqOrgId) && Objects.nonNull(reqTenantId)) {
            allOrganizationMap.put(reqOrgId, reqTenantId);
        } else {
            allOrganizationMap = sysOrganizationService.getAllOrganizationMap();
        }
        Date now = new Date();
        // 获取注册的内置角色
        SysBuildInRole sysBuildInRole = getBuildInRoleByCode(ORDINARY_EMPLOYEES_ROLE_CODE);
        if (Objects.isNull(sysBuildInRole)) {
            throw new ServiceException(AdminErrorCode.ROLE_CODE_DOES_NOT_EXIST);
        }
//        // 排除掉预置的4个试用组织
//        Map<Long, Long> orgTenantMap = new HashMap<>();
//        for (Map.Entry<Long, Long> entry : allOrganizationMap.entrySet()) {
//            if (!EmployeesNumEnum.checkTenantId(entry.getValue())) {
//                orgTenantMap.put(entry.getKey(), entry.getValue());
//            }
//        }
        // 获取内置的角色菜单
        List<Long> buildRoleMenuIds = buildInRoleService.getMenuIdByBuildInRoleId(sysBuildInRole.getRoleId());
        buildAndSaveRoleMenuPermission(allOrganizationMap, sysBuildInRole, now, buildRoleMenuIds);
    }

    private void buildAndSaveRoleMenuPermission(Map<Long, Long> allOrganizationMap, SysBuildInRole sysBuildInRole, Date now, List<Long> buildRoleMenuIds) {
        if (CollUtil.isEmpty(allOrganizationMap) || CollUtil.isEmpty(buildRoleMenuIds)) {
            throw new ServiceException(AdminErrorCode.ORGANIZATION_OR_PRESET_ROLE_IS_EMPTY);
        }

        //查询内置角色 禁止访问系统制单的菜单id
        List<Long> unSelectedSystemShowMenus = getUnSelectedSystemShowMenus(buildRoleMenuIds, sysBuildInRole.getRoleId());
        List<SysRole> sysRoles = new ArrayList<>();
        List<SysRoleMenu> sysRoleMenus = new ArrayList<>();
        List<SysRoleDataPermission> sysRoleDataPermissions = new ArrayList<>();
        for (Map.Entry<Long, Long> orgEntry : allOrganizationMap.entrySet()) {
            Long orgId = orgEntry.getKey();
            Long tenantId = orgEntry.getValue();
            SysRole sysRole = new SysRole();
            long roleId = IdWorker.getId();
            sysRole.setRoleId(roleId);
            sysRole.setRoleName(sysBuildInRole.getRoleName());
            sysRole.setRoleCode(sysBuildInRole.getRoleCode());
            sysRole.setRoleType(sysBuildInRole.getRoleType());
            sysRole.setBuildInRoleId(sysBuildInRole.getRoleId());
            sysRole.setRemarks(sysBuildInRole.getRemarks());
            sysRole.setRoleStatus(0);
            sysRole.setCreateTime(now);
            sysRole.setCreateBy(CommonConstants.SYSTEM_BY);
            sysRole.setUpdateTime(now);
            sysRole.setUpdateBy(CommonConstants.SYSTEM_BY);
            sysRole.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            sysRole.setOrgId(orgId);
            sysRole.setTenantId(tenantId);
            sysRoles.add(sysRole);
            for (Long buildRoleMenuId : buildRoleMenuIds) {
                SysRoleMenu rm = new SysRoleMenu();
                rm.setRoleId(roleId);
                rm.setMenuId(buildRoleMenuId);
                if (CollUtil.isNotEmpty(unSelectedSystemShowMenus) && unSelectedSystemShowMenus.contains(buildRoleMenuId)) {
                    rm.setIsSystemCreatedShow(Boolean.FALSE);
                }
                rm.setTenantId(tenantId);
                sysRoleMenus.add(rm);
            }
            SysRoleDataPermission ndp = new SysRoleDataPermission();
            ndp.setPermissionId(IdWorker.getId());
            ndp.setRoleId(sysRole.getRoleId());
            ndp.setDataScopeType(DataScopeEnum.SELF.getKey());
            ndp.setTenantId(tenantId);
            sysRoleDataPermissions.add(ndp);
        }
        saveRoleMenuPermission(sysRoles, sysRoleMenus, sysRoleDataPermissions);
    }

    private void saveRoleMenuPermission(List<SysRole> sysRoles, List<SysRoleMenu> sysRoleMenus, List<SysRoleDataPermission> sysRoleDataPermissions) {
        sysRoleService.batchInsertRole(sysRoles);
        // 赋予默认菜单权限
        sysRoleMenuService.getBaseMapper().batchSaveRoleMenu(sysRoleMenus);
        // 赋予默认数据权限
        sysRoleDataPermissionService.getBaseMapper().batchInsert(sysRoleDataPermissions);
    }

    @Transactional(rollbackFor = Exception.class)
    public void initTrialDefaultOrgRoleAndPermission() {
        // 获取所有试用的租户
        EmployeesNumEnum[] values = EmployeesNumEnum.values();
        List<Long> allTrialTenantId = Arrays.stream(values).map(EmployeesNumEnum::getTenantId).toList();
        // 获取所有试用的组织
        List<SysOrganization> organizations = sysOrganizationService.getAllOrganizationByTenantIds(allTrialTenantId);
        if (CollUtil.isEmpty(organizations)) {
            throw new ServiceException(AdminErrorCode.DEFAULT_ORGANIZATION_NOT_EXIST);
        }
        // 获取试用的的内置角色
        SysBuildInRole sysBuildInRole = getBuildInRoleByCode(TRIAL_DEFAULT_ROLE_CODE);
        if (Objects.isNull(sysBuildInRole)) {
            throw new ServiceException(AdminErrorCode.DEFAULT_TRIAL_ROLE_CODE_DOES_NOT_EXIST);
        }
        // 获取试用的内置角色菜单
        List<Long> buildInRoleMenuIds = buildInRoleService.getMenuIdByBuildInRoleId(sysBuildInRole.getRoleId());
        Map<Long, Long> allOrganizationMap = organizations.stream().collect(Collectors.toMap(SysOrganization::getTenantId, SysOrganization::getOrgId));
        String roleName = sysBuildInRole.getRoleName();
        // 获取各版本的内置菜单权限
        for (EmployeesNumEnum employeesNumEnum : values) {
            Date now = new Date();
            Long pvId = employeesNumEnum.getPvId();
            Long tenantId = employeesNumEnum.getTenantId();
            Set<Long> pvMenuList = sysRoleMenuService.getPvMenuList(pvId);
            Set<Long> menus = CollUtil.intersectionDistinct(buildInRoleMenuIds, pvMenuList);
            Map<Long, Long> organizationMap = new HashMap<>();
            organizationMap.put(allOrganizationMap.get(tenantId), tenantId);
            sysBuildInRole.setRoleName(employeesNumEnum.getPvName() + roleName);
            buildAndSaveRoleMenuPermission(organizationMap, sysBuildInRole, now, Lists.newArrayList(menus));
        }
    }

    public List<Long> getUnSelectedSystemShowMenus(List<Long> buildRoleMenuIds, Long fromId) {
        return buildInRoleMenuMapper.getUnSelectedSystemShowMenus(buildRoleMenuIds, fromId);
    }
}

