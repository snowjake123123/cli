package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.google.common.collect.Sets;
import com.huake.erp.hr.dao.HrEmployeeFileMapper;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.vo.req.HrEmployeeFilePageReqVo;
import com.huake.erp.hr.vo.req.HrEmployeeFileSelectReqVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileDeptPostRespVo;
import com.huake.erp.model.base.enums.DataScopeCustomTypeEnum;
import com.huake.erp.model.base.enums.DataScopeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysRoleDataPermissionMapper;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysRoleDataPermission;
import com.huake.erp.user.entity.SysRoleDataPermissionCustom;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.vo.resp.CurrUserRoleRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 员工档案列表数据权限服务
 * 基于登录人关联的 HR Employee 主体进行全套重构验证
 *
 * @author lwk
 * @since 2026-04-18
 */
@Slf4j
@Service
public class HrEmployeePermissionService {

    // 员工档案菜单ID
    private static final Long EMPLOYEE_FILE_MENU_ID = 2045059787951230976L;
    @Resource
    private SysRoleDataPermissionMapper roleDataPermissionMapper;
    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private HrEmployeeFileDeptPostService employeeFileDeptPostService;
    @Resource
    private HrEmployeeFileMapper hrEmployeeFileMapper;

    /**
     * 为查询请求注入数据权限条件
     *
     * @param reqVo 查询请求
     * @param user  当前登录用户
     */
    public void applyPermission(HrEmployeeFilePageReqVo reqVo, SecurityUserInfo user) {
        // 1. 总经理直接放行
        if (user.isOrgGeneralManager()) {
            reqVo.setHasAllPermission(true);
            return;
        }

        // 2. 获取当前用户相关的角色IDs
        List<Long> roleIds = user.getRoleList().stream()
                .filter(role -> Objects.equals(role.getOrgId(), user.getOrgId()))
                .map(CurrUserRoleRespVo::getRoleId).toList();

        if (CollUtil.isEmpty(roleIds)) {
            // 无角色时不放行，直接返回，MyBatis 统一按 1=0 拦截
            return;
        }

        // 3. 读取当前菜单的权限配置
        List<SysRoleDataPermission> dataPermissions = roleDataPermissionMapper.getRolePermissionByRoleIdsAndMenuId(roleIds, EMPLOYEE_FILE_MENU_ID);
        if (CollUtil.isEmpty(dataPermissions)) {
            // 没有特定例外配置，降级使用角色自带基础权限
            dataPermissions = roleDataPermissionMapper.selectList(new LambdaQueryWrapper<SysRoleDataPermission>()
                    .in(SysRoleDataPermission::getRoleId, roleIds));
        }

        // 无任何数据权限配置时不再直接拦截：按空权限类型继续走主流程，
        // 有档案绑定时自然降级为仅本人（普通员工至少可选择本人员工档案），无档案绑定仍按 1=0 拦截

        Set<Integer> permissionTypes = dataPermissions.stream()
                .map(SysRoleDataPermission::getDataScopeType).collect(Collectors.toSet());

        if (permissionTypes.contains(DataScopeEnum.ALL.getKey())) {
            reqVo.setHasAllPermission(true);
            return;
        }

        // 4. 获取登录人对应的 HR 员工记录
        Long currentEmployeeId = getEmployeeIdByUserId(user.getUserId());
        if (currentEmployeeId == null && !permissionTypes.contains(DataScopeEnum.CUSTOM.getKey())) {
            return;
        }

        Set<Long> allowedDeptIds = Sets.newHashSet();
        Set<Long> allowedEmployeeIds = Sets.newHashSet();
        Long orgId = user.getOrgId();

        // 仅当用户存在合法 HR 员工身份时，才处理以下基于此员工身份的相对权限
        if (currentEmployeeId != null) {
            allowedEmployeeIds.add(currentEmployeeId);
            // DEPT 本部门
            if (permissionTypes.contains(DataScopeEnum.DEPT.getKey())) {
                allowedDeptIds.addAll(getCurrentEmployeeDeptIds(currentEmployeeId));
            }

            // DEPT_WITH_SUB 本部门及下属部门
            if (permissionTypes.contains(DataScopeEnum.DEPT_WITH_SUB.getKey())) {
                Set<Long> ownDeptIds = getCurrentEmployeeDeptIds(currentEmployeeId);
                allowedDeptIds.addAll(ownDeptIds);
                if (CollUtil.isNotEmpty(ownDeptIds)) {
                    allowedDeptIds.addAll(sysDeptService.getDeptIdsWithSubByDeptIds(ownDeptIds.stream().toList()));
                }
            }

            // 各种下属 (向下级递归取)
            if (permissionTypes.contains(DataScopeEnum.ALL_WITH_UNDERLING.getKey())
                    || permissionTypes.contains(DataScopeEnum.LEADER_WITH_UNDERLING.getKey())) {
                allowedEmployeeIds.addAll(employeeFileDeptPostService.getBaseMapper().getScopeAsLeaderWithSub(orgId, currentEmployeeId));
            } else if (permissionTypes.contains(DataScopeEnum.DIRECTION_LEADER_WITH_UNDERLING.getKey())) {
                allowedEmployeeIds.addAll(employeeFileDeptPostService.getBaseMapper().getScopeAsDirectionLeaderWithSub(orgId, currentEmployeeId));
            } else if (permissionTypes.contains(DataScopeEnum.CHARGE_LEADER_WITH_UNDERLING.getKey())) {
                allowedEmployeeIds.addAll(employeeFileDeptPostService.getBaseMapper().getScopeAsChargeLeaderWithSub(orgId, currentEmployeeId));
            }
        }

        // DIRECTION_LEADER_DEPT / DIRECTION_LEADER_DEPT_WITH_SUB 主管部门：按部门负责人（账号维度）取主管部门，
        // 与用户侧数据权限的部门主管口径同源（sys_dept.dept_leader）；配置带子部门时叠加递归子部门
        if (permissionTypes.contains(DataScopeEnum.DIRECTION_LEADER_DEPT.getKey())
                || permissionTypes.contains(DataScopeEnum.DIRECTION_LEADER_DEPT_WITH_SUB.getKey())) {
            Set<Long> ledDeptIds = getLedDeptIds(user.getUserId(), orgId);
            if (CollUtil.isNotEmpty(ledDeptIds)
                    && permissionTypes.contains(DataScopeEnum.DIRECTION_LEADER_DEPT_WITH_SUB.getKey())) {
                ledDeptIds.addAll(sysDeptService.getDeptIdsWithSubByDeptIds(ledDeptIds.stream().toList()));
            }
            allowedDeptIds.addAll(ledDeptIds);
        }

        // CUSTOM 自定义
        if (permissionTypes.contains(DataScopeEnum.CUSTOM.getKey())) {
            Set<Long> customUserIds = Sets.newHashSet();
            for (SysRoleDataPermission permission : dataPermissions) {
                if (!DataScopeEnum.CUSTOM.getKey().equals(permission.getDataScopeType())) {
                    continue;
                }
                roleDataPermissionService.dealCustomDataPermission(permission);
                List<SysRoleDataPermissionCustom> customs = permission.getCustoms();
                if (CollUtil.isEmpty(customs)) {
                    continue;
                }
                for (SysRoleDataPermissionCustom custom : customs) {
                    if (DataScopeCustomTypeEnum.DEPT.getKey().equals(custom.getObjType())) {
                        Arrays.stream(custom.getObjIds().split(",")).map(Long::valueOf).forEach(allowedDeptIds::add);
                    } else if (DataScopeCustomTypeEnum.PERSON.getKey().equals(custom.getObjType())) {
                        Arrays.stream(custom.getObjIds().split(",")).map(Long::valueOf).forEach(customUserIds::add);
                    }
                }
            }
            if (CollUtil.isNotEmpty(customUserIds)) {
                List<HrEmployeeFileBase> customEmployees = hrEmployeeFileMapper.selectList(
                        new LambdaQueryWrapper<HrEmployeeFileBase>().in(HrEmployeeFileBase::getUserId, customUserIds));
                if (CollUtil.isNotEmpty(customEmployees)) {
                    customEmployees.forEach(e -> allowedEmployeeIds.add(e.getId()));
                }
            }
        }

        // 当集合都不为空时才往 request 里面塞（为空直接留在 null 态均能触发 xml 中的 otherwise 1=0）
        if (CollUtil.isNotEmpty(allowedDeptIds)) {
            reqVo.setPermissionDeptIds(allowedDeptIds);
        }
        if (CollUtil.isNotEmpty(allowedEmployeeIds)) {
            reqVo.setPermissionEmployeeIds(allowedEmployeeIds);
        }
    }

    /**
     * 为员工候选选择场景生成数据权限条件（与候选下拉、被面谈人保存校验共用同一口径）。
     *
     * <p>权限条件只由服务端根据当前用户计算并写入 reqVo，不信任请求携带的权限字段；
     * 非总经理按员工档案菜单的角色数据权限计算部门/人员集合：有档案绑定时至少包含本人，
     * 下属范围严格按角色配置的下属类权限类型圈定（与员工档案列表口径一致），
     * 未配置下属类权限（如仅自己）不叠加汇报关系下级；
     * 无任何配置且无档案绑定时 SQL 以 1=0 拦截。
     *
     * @param reqVo 员工选择请求条件
     * @param user  当前登录用户
     */
    public void applyPermissionForSelect(HrEmployeeFileSelectReqVo reqVo, SecurityUserInfo user) {
        // 权限条件只由服务端生成，不能沿用请求携带的权限标记或范围。
        reqVo.setOrgId(user.getOrgId());
        reqVo.setHasAllPermission(false);
        reqVo.setPermissionDeptIds(null);
        reqVo.setPermissionEmployeeIds(null);
        // 1. 总经理直接放行
        if (user.isOrgGeneralManager()) {
            reqVo.setHasAllPermission(true);
            return;
        }

        // 2. 获取当前用户相关的角色IDs
        List<Long> roleIds = user.getRoleList().stream()
                .filter(role -> Objects.equals(role.getOrgId(), user.getOrgId()))
                .map(CurrUserRoleRespVo::getRoleId).toList();

        if (CollUtil.isEmpty(roleIds)) {
            // 无角色时不放行，直接返回，MyBatis 统一按 1=0 拦截
            return;
        }

        // 3. 读取当前菜单的权限配置
        List<SysRoleDataPermission> dataPermissions = roleDataPermissionMapper.getRolePermissionByRoleIdsAndMenuId(roleIds, EMPLOYEE_FILE_MENU_ID);
        if (CollUtil.isEmpty(dataPermissions)) {
            // 没有特定例外配置，降级使用角色自带基础权限
            dataPermissions = roleDataPermissionMapper.selectList(new LambdaQueryWrapper<SysRoleDataPermission>()
                    .in(SysRoleDataPermission::getRoleId, roleIds));
        }

        // 无任何数据权限配置时不再直接拦截：按空权限类型继续走主流程，
        // 有档案绑定时自然降级为仅本人（普通员工至少可选择本人员工档案），无档案绑定仍按 1=0 拦截

        Set<Integer> permissionTypes = dataPermissions.stream()
                .map(SysRoleDataPermission::getDataScopeType).collect(Collectors.toSet());

        if (permissionTypes.contains(DataScopeEnum.ALL.getKey())) {
            reqVo.setHasAllPermission(true);
            return;
        }

        // 4. 获取登录人对应的 HR 员工记录
        Long currentEmployeeId = getEmployeeIdByUserId(user.getUserId());
        if (currentEmployeeId == null && !permissionTypes.contains(DataScopeEnum.CUSTOM.getKey())) {
            return;
        }

        Set<Long> allowedDeptIds = Sets.newHashSet();
        Set<Long> allowedEmployeeIds = Sets.newHashSet();
        Long orgId = user.getOrgId();

        // 仅当用户存在合法 HR 员工身份时，才处理以下基于此员工身份的相对权限
        if (currentEmployeeId != null) {
            allowedEmployeeIds.add(currentEmployeeId);
            // DEPT 本部门
            if (permissionTypes.contains(DataScopeEnum.DEPT.getKey())) {
                allowedDeptIds.addAll(getCurrentEmployeeDeptIds(currentEmployeeId));
            }

            // DEPT_WITH_SUB 本部门及下属部门
            if (permissionTypes.contains(DataScopeEnum.DEPT_WITH_SUB.getKey())) {
                Set<Long> ownDeptIds = getCurrentEmployeeDeptIds(currentEmployeeId);
                allowedDeptIds.addAll(ownDeptIds);
                if (CollUtil.isNotEmpty(ownDeptIds)) {
                    allowedDeptIds.addAll(sysDeptService.getDeptIdsWithSubByDeptIds(ownDeptIds.stream().toList()));
                }
            }

            // 各种下属 (向下级递归取)，严格按角色配置的数据权限类型圈定：
            // 未配置下属类权限（如仅自己）不叠加汇报关系下级，与员工档案列表（applyPermission）口径一致
            if (permissionTypes.contains(DataScopeEnum.ALL_WITH_UNDERLING.getKey())
                    || permissionTypes.contains(DataScopeEnum.LEADER_WITH_UNDERLING.getKey())) {
                allowedEmployeeIds.addAll(employeeFileDeptPostService.getBaseMapper().getScopeAsLeaderWithSub(orgId, currentEmployeeId));
            } else if (permissionTypes.contains(DataScopeEnum.DIRECTION_LEADER_WITH_UNDERLING.getKey())) {
                allowedEmployeeIds.addAll(employeeFileDeptPostService.getBaseMapper().getScopeAsDirectionLeaderWithSub(orgId, currentEmployeeId));
            } else if (permissionTypes.contains(DataScopeEnum.CHARGE_LEADER_WITH_UNDERLING.getKey())) {
                allowedEmployeeIds.addAll(employeeFileDeptPostService.getBaseMapper().getScopeAsChargeLeaderWithSub(orgId, currentEmployeeId));
            }
        }

        // DIRECTION_LEADER_DEPT / DIRECTION_LEADER_DEPT_WITH_SUB 主管部门：按部门负责人（账号维度）取主管部门，
        // 与用户侧数据权限的部门主管口径同源（sys_dept.dept_leader）；配置带子部门时叠加递归子部门
        if (permissionTypes.contains(DataScopeEnum.DIRECTION_LEADER_DEPT.getKey())
                || permissionTypes.contains(DataScopeEnum.DIRECTION_LEADER_DEPT_WITH_SUB.getKey())) {
            Set<Long> ledDeptIds = getLedDeptIds(user.getUserId(), orgId);
            if (CollUtil.isNotEmpty(ledDeptIds)
                    && permissionTypes.contains(DataScopeEnum.DIRECTION_LEADER_DEPT_WITH_SUB.getKey())) {
                ledDeptIds.addAll(sysDeptService.getDeptIdsWithSubByDeptIds(ledDeptIds.stream().toList()));
            }
            allowedDeptIds.addAll(ledDeptIds);
        }

        // CUSTOM 自定义
        if (permissionTypes.contains(DataScopeEnum.CUSTOM.getKey())) {
            Set<Long> customUserIds = Sets.newHashSet();
            for (SysRoleDataPermission permission : dataPermissions) {
                if (!DataScopeEnum.CUSTOM.getKey().equals(permission.getDataScopeType())) {
                    continue;
                }
                roleDataPermissionService.dealCustomDataPermission(permission);
                List<SysRoleDataPermissionCustom> customs = permission.getCustoms();
                if (CollUtil.isEmpty(customs)) {
                    continue;
                }
                for (SysRoleDataPermissionCustom custom : customs) {
                    if (DataScopeCustomTypeEnum.DEPT.getKey().equals(custom.getObjType())) {
                        Arrays.stream(custom.getObjIds().split(",")).map(Long::valueOf).forEach(allowedDeptIds::add);
                    } else if (DataScopeCustomTypeEnum.PERSON.getKey().equals(custom.getObjType())) {
                        Arrays.stream(custom.getObjIds().split(",")).map(Long::valueOf).forEach(customUserIds::add);
                    }
                }
            }
            if (CollUtil.isNotEmpty(customUserIds)) {
                List<HrEmployeeFileBase> customEmployees = hrEmployeeFileMapper.selectList(
                        new LambdaQueryWrapper<HrEmployeeFileBase>().in(HrEmployeeFileBase::getUserId, customUserIds));
                if (CollUtil.isNotEmpty(customEmployees)) {
                    customEmployees.forEach(e -> allowedEmployeeIds.add(e.getId()));
                }
            }
        }

        // 当集合都不为空时才往 request 里面塞（为空直接留在 null 态均能触发 xml 中的 otherwise 1=0）
        if (CollUtil.isNotEmpty(allowedDeptIds)) {
            reqVo.setPermissionDeptIds(allowedDeptIds);
        }
        if (CollUtil.isNotEmpty(allowedEmployeeIds)) {
            reqVo.setPermissionEmployeeIds(allowedEmployeeIds);
        }
    }

    /**
     * 获取指定员工绑定的各个部门明细IDs
     */
    private Set<Long> getCurrentEmployeeDeptIds(Long employeeId) {
        return employeeFileDeptPostService.getDeptPostListByEmployeeId(employeeId).stream()
                .map(HrEmployeeFileDeptPostRespVo::getDeptId).collect(Collectors.toSet());
    }

    /**
     * 查询当前用户在指定组织下担任部门负责人（主管部门）的部门ID集合
     *
     * @param userId 当前用户账号id
     * @param orgId  组织id
     * @return 部门负责人对应的部门id集合
     */
    private Set<Long> getLedDeptIds(Long userId, Long orgId) {
        return sysDeptService.lambdaQuery()
                .eq(SysDept::getDeptLeader, userId)
                .eq(SysDept::getOrgId, orgId)
                .list().stream()
                .map(SysDept::getDeptId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    /**
     * 根据用户ID查询关联的员工ID
     */
    public Long getEmployeeIdByUserId(Long userId) {
        if (userId == null) {
            return null;
        }
        HrEmployeeFileBase employee = hrEmployeeFileMapper.selectOne(new LambdaQueryWrapper<HrEmployeeFileBase>()
                .eq(HrEmployeeFileBase::getUserId, userId)
                .last("LIMIT 1"));
        return employee != null ? employee.getId() : null;
    }
}
