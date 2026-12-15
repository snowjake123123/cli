package com.huake.erp.user.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.DataScopeCustomTypeEnum;
import com.huake.erp.model.base.enums.DataScopeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.vo.req.SysRoleAuthVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysRoleDataPermissionMapper;
import com.huake.erp.user.dao.SysRoleMapper;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysRoleDataPermission;
import com.huake.erp.user.entity.SysRoleDataPermissionCustom;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.RoleTypeEnum;
import com.huake.erp.user.vo.resp.CurrUserRoleRespVo;
import com.huake.erp.user.vo.resp.SysAuthUserAndDeptVo;
import com.huake.erp.user.vo.resp.SysTenantOrgVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 角色菜单数据权限关系表(SysRoleDataPermission)表服务实现类
 *
 * @author sunxk
 * @since 2023-07-03
 */
@Slf4j
@Service
public class SysRoleDataPermissionService extends ServiceImpl<SysRoleDataPermissionMapper, SysRoleDataPermission> {

    @Resource
    private SysRoleDataPermissionMapper roleDataPermissionMapper;

    @Resource
    private SysRoleDataPermissionCustomService roleDataPermissionCustomService;

    @Resource
    private SysUserAuthScopeService userAuthScopeService;

    @Resource
    private SysUserDeptService userDeptService;

    @Resource
    private SysDeptService deptService;

    @Resource
    private SysUserQueryService sysUserQueryService;

    @Resource
    private SysUserRoleService userRoleService;

    @Resource
    private SysRoleMenuService sysRoleMenuService;

    @Resource
    private SysRoleMapper sysRoleMapper;


    /**
     * 通过ID查询单条数据
     *
     * @param roleId 角色id
     * @return 实例对象
     */
    public SysRoleDataPermission queryRoleMenuPermission(Long roleId) {
        SysRoleDataPermission dataPermission = this.getRolePermissionByRoleId(roleId);
        if (Objects.nonNull(dataPermission)) {
            dealCustomDataPermission(dataPermission);
        }
        return dataPermission;
    }

    public void dealCustomDataPermission(SysRoleDataPermission dataPermission) {
        if (!DataScopeEnum.CUSTOM.getKey().equals(dataPermission.getDataScopeType())) {
            return;
        }
        List<SysRoleDataPermissionCustom> permissionCustoms =
                roleDataPermissionCustomService.getByPermissionId(dataPermission.getPermissionId());
        Map<Integer, SysRoleDataPermissionCustom> objMap = permissionCustoms.stream()
                .collect(Collectors.toMap(SysRoleDataPermissionCustom::getObjType, Function.identity()));
        if (objMap.containsKey(DataScopeCustomTypeEnum.DEPT.getKey())) {
            // 查询部门名称信息
            SysRoleDataPermissionCustom custom = objMap.get(DataScopeCustomTypeEnum.DEPT.getKey());
            List<DownListVo> objList = new ArrayList<>();
            List<SysDept> depts = deptService.listByIds(Arrays.asList(custom.getObjIds().split(StrPool.COMMA)));
            for (SysDept dept : depts) {
                objList.add(new DownListVo(dept.getDeptId(), dept.getDeptName(), null));
            }
            custom.setObjList(objList);
        }
        if (objMap.containsKey(DataScopeCustomTypeEnum.PERSON.getKey())) {
            // 查询用户名称信息
            SysRoleDataPermissionCustom custom = objMap.get(DataScopeCustomTypeEnum.PERSON.getKey());
            List<DownListVo> objList = new ArrayList<>();
            List<String> userIdStr = Arrays.asList(custom.getObjIds().split(StrPool.COMMA));
            List<SysUser> users = sysUserQueryService.getUserByIds(userIdStr.stream().map(Long::valueOf).toList());
            for (SysUser user : users) {
                objList.add(new DownListVo(user.getUserId(), user.getRealName(), null));
            }
            custom.setObjList(objList);
        }
        dataPermission.setCustoms(permissionCustoms);
    }


    /**
     * 对角色进行数据授权
     *
     * @param roleAuthVo 数据授权信息
     * @return 授权结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> saveRoleDataPermission(SysRoleAuthVo roleAuthVo) {
        SysRoleDataPermission roleDataPermission = BeanUtil.copyProperties(roleAuthVo, SysRoleDataPermission.class);
        // 校验参数
        validParam(roleDataPermission);
        Long tenantId = SecurityUtil.getUser().getTenantId();
        Long roleId = roleDataPermission.getRoleId();
        roleDataPermission.setTenantId(tenantId);
        SysRoleDataPermission dataPermission = this.getRolePermissionByRoleId(roleId);
        if (Objects.nonNull(dataPermission)) {
            super.removeById(dataPermission.getPermissionId());
            roleDataPermissionCustomService.deleteByPermissionId(dataPermission.getPermissionId());
        }
        // 保存数据
        save(roleDataPermission);
        if (DataScopeEnum.CUSTOM.getKey().equals(roleDataPermission.getDataScopeType())) {
            // 保存自定义授权信息
            List<SysRoleDataPermissionCustom> customs = roleDataPermission.getCustoms();
            customs.forEach(custom -> {
                custom.setPermissionId(roleDataPermission.getPermissionId());
                custom.setTenantId(tenantId);
            });
            roleDataPermissionCustomService.saveBatch(customs);
        }
        return BaseResult.ofSuccess();
    }

    private void validParam(SysRoleDataPermission roleDataPermission) {
        if (DataScopeEnum.CUSTOM.getKey().equals(roleDataPermission.getDataScopeType())) {
            List<SysRoleDataPermissionCustom> customs = roleDataPermission.getCustoms();
            if (CollUtil.isEmpty(customs)) {
                throw new ServiceException(CommonErrorCode.CUSTOM_DATA_PERMISSION_RANGE_CANNOT_BE_EMPTY);
            }
            for (SysRoleDataPermissionCustom custom : customs) {
                if (Objects.isNull(custom.getObjType()) || CharSequenceUtil.isBlank(custom.getObjIds())) {
                    throw new ServiceException(CommonErrorCode.CUSTOM_DATA_PERMISSION_CUSTOM_RANGE_AND_CUSTOM_TYPE_CANNOT_BE_EMPTY);
                }
            }
        }
    }

    private SysRoleDataPermission getRolePermissionByRoleId(Long roleId) {
        List<SysRoleDataPermission> dataPermissions = getRolePermissionByRoleIds(Lists.newArrayList(roleId));
        if (CollUtil.isNotEmpty(dataPermissions)) {
            return dataPermissions.get(0);
        }
        return null;
    }

    private List<SysRoleDataPermission> getRolePermissionByRoleIds(Collection<Long> roleIds) {
        LambdaQueryWrapper<SysRoleDataPermission> luq = new LambdaQueryWrapper<>();
        luq.in(SysRoleDataPermission::getRoleId, roleIds);
        return roleDataPermissionMapper.selectList(luq);
    }

    private List<SysRoleDataPermission> getRolePermissionByRoleIdsAndMenuId(List<Long> roleIds, Long menuId) {
        log.info("menuId:{}", menuId);
        return roleDataPermissionMapper.getRolePermissionByRoleIdsAndMenuId(roleIds, menuId);
    }


    /**
     * 查询指定用户拥有的角色id
     *
     * @param userId 用户id
     * @return 角色id集合
     */
    public List<SysRoleDataPermission> getRolePermissionByUserId(Long userId, Long orgId) {
        // 查询用户的所有角色ID
        Set<Long> roleIds = userRoleService.getRoleIdsByUserIdAndOrgId(userId, orgId);
        if (CollUtil.isEmpty(roleIds)) {
            return CollUtil.newArrayList();
        }
        return getRolePermissionByRoleIds(roleIds);
    }

    /**
     * 查询当前人的数据权限范围
     * PS：返回空说明无权限  返回最大权限标识0 最大权限说明不受权限控制
     *
     * @param user 当前登录人
     * @return 该用户在该菜单下的权限范围
     */
    @Cacheable(cacheNames = "user:scope", key = "#user.userId+\".\"+#menuKey", sync = true)
    public Set<Long> getCurrentUserAuthScopeUser(SecurityUserInfo user, String menuKey) {
        if (Objects.isNull(user) || Objects.isNull(user.getUserId())) {
            return Sets.newHashSet();
        }
        // 如果是总经理权限 直接返回最大权限标识0
        if (user.isOrgGeneralManager()) {
            return Sets.newHashSet(NumberConstants.LONG_ZERO);
        }
        // 查询当前登录人拥有的所有角色
        List<Long> roleIds = user.getRoleList().stream()
                .filter(role -> Objects.equals(role.getOrgId(), user.getOrgId()))
                .map(CurrUserRoleRespVo::getRoleId).toList();
        if (CollUtil.isEmpty(roleIds)) {
            log.error("the user without role! userId = {}, orgId = {}", user.getUserId(), user.getOrgId());
            throw new ServiceException(CommonErrorCode.USER_NOT_CONFIGURED_ROLE_PERMISSIONS);
        }
        // 查询当前人当前菜单或者页签的数据权限范围
        List<SysRoleDataPermission> dataPermissions = Lists.newArrayList();
        if (ObjectUtil.isNotEmpty(menuKey)) {
            // 菜单、页签数据权限优先级高于角色数据权限
            dataPermissions = this.getRolePermissionByRoleIdsAndMenuId(roleIds, Long.valueOf(menuKey));
        }
        if (CollUtil.isEmpty(dataPermissions)) {
            dataPermissions = this.getRolePermissionByRoleIds(roleIds);
        }
        // 获取当前菜单是否可以看到 系统制单
        Boolean currentUserHasSystemShow = Boolean.TRUE;
        if (ObjectUtil.isNotNull(menuKey) && CharSequenceUtil.isNotBlank(menuKey)) {
            try {
                // 安全转换 + 防止返回null
                Long menuId = Long.parseLong(menuKey.trim());
                Boolean hasShow = sysRoleMenuService.currentUserHasSystemShow(roleIds, menuId);
                // 若服务返回null，保持默认true
                currentUserHasSystemShow = ObjectUtil.defaultIfNull(hasShow, true);
            } catch (NumberFormatException e) {
                // menuKey不是数字 → 保持默认权限
                currentUserHasSystemShow = true;
            }
        }

        return getUserScopeByDataPermission(user, dataPermissions, currentUserHasSystemShow);
        // 当前用户存在访问的菜单权限
//        if (user.getMenuList().stream().anyMatch(menu -> StringUtils.equals(String.valueOf(menu.getMenuId()), menuKey))) {
//            // 查询该用户对应的所有角色下该菜单的数据权限设置信息
//            return getUserScopeByDataPermission(user, dataPermissions);
//        }
        // 用户不存在访问的菜单权限
//        return Sets.newHashSet(CommonConstants.SYSTEM_REDUNDANCY);
    }


    /**
     * 判断当前登录人是否含有全部数据权限的角色或当前菜单是否含有是全部例外权限
     * ps: 如果是总经理角色 直接返回true 总经理角色不需要授权角色菜单等权限，自动继承租户版本的所有权限，且数据权限为全部数据
     *
     * @param user    登录用户
     * @param menuKey 当前菜单
     * @return true or false
     */
    public boolean judgeContainAllDataPermission(SecurityUserInfo user, String menuKey) {
        for (CurrUserRoleRespVo sysRole : user.getRoleList()) {
            if (Objects.equals(sysRole.getRoleType(), RoleTypeEnum.GENERAL_MANAGER.getRoleType())) {
                return true;
            }
        }
        Set<Long> authScopeUser = getCurrentUserAuthScopeUser(user, menuKey);
        return authScopeUser.contains(NumberConstants.LONG_ZERO);
    }

    /**
     * 查询当前人的数据权限范围
     *
     * @param user 当前登录人
     * @return 该用户在该菜单下的权限范围
     */
    public Set<Long> getCurrentUserAuthScopeUserIds(SecurityUserInfo user) {
        HttpServletRequest request = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
        String menuKey = request.getHeader(CommonConstants.MENU_KEY);
        Set<Long> authScopeUser = getCurrentUserAuthScopeUser(user, menuKey);
        // 返回包含0说明是最大权限 查询组织下所有用户ID
        if (authScopeUser.contains(0L)) {
            return Sets.newHashSet(sysUserQueryService.getOrgUserIds(user.getOrgId()));
        }
        return authScopeUser;
    }

    /**
     * 查询当前用户在指定源组织下的数据权限范围用户ID集合
     * <p>
     * 用于从租户导入用户场景：按 sourceOrgId 下当前用户所属角色的数据权限过滤，
     * 确保与切换到该组织后查询用户列表（api/user/page）的数据范围保持一致。
     * <p>
     * 与 {@link com.huake.erp.user.aspect.DataScopeAspect#handleDataScope} 保持同口径：
     * 1. 租户管理员直接返回最大权限标识 {0}（切面层对租户管理员跳过过滤）
     * 2. 通过 accountId 定位该人在 sourceOrgId 组织下的真实 user_id（同一账号在不同组织下 user_id 不同，
     *    不能用 originalUser.getUserId()，否则会因 userId 不匹配而查不到源组织下的角色绑定）
     * 3. 构造源组织上下文的 SecurityUserInfo 副本，自调用 getCurrentUserAuthScopeUser 绕过 @Cacheable
     *    （缓存 key 不含 orgId，跨组织场景需实时计算），内部对源组织总经理角色同样短路返回 {0}
     *
     * @param user        当前登录用户（原始用户）
     * @param sourceOrgId 源组织ID
     * @param menuKey     菜单key（可空，空时使用角色数据权限）
     * @return 该用户在源组织下的权限范围用户ID集合；返回包含 0 表示最大权限（不受限制）
     */
    public Set<Long> getUserAuthScopeForOrg(SecurityUserInfo user, Long sourceOrgId, String menuKey) {
        if (Objects.isNull(user) || Objects.isNull(user.getUserId()) || Objects.isNull(sourceOrgId)) {
            return Sets.newHashSet();
        }
        // 与 DataScopeAspect 保持一致：租户管理员直接返回最大权限标识，切面层会跳过过滤
        if (Boolean.TRUE.equals(user.getIsTenantAdmin())) {
            return Sets.newHashSet(NumberConstants.LONG_ZERO);
        }
        // 通过 accountId 定位该人在 sourceOrgId 组织下的真实 user_id
        // 同一账号在每个组织下有独立的 sys_user 记录（不同 user_id），不能用 originalUser.getUserId()
        Long accountId = user.getAccountId();
        if (Objects.isNull(accountId)) {
            return Sets.newHashSet();
        }
        List<SysTenantOrgVo> tenantOrgVos = sysUserQueryService.getTenantOrgByAccountId(accountId);
        if (CollUtil.isEmpty(tenantOrgVos)) {
            return Sets.newHashSet();
        }
        Long sourceOrgUserId = tenantOrgVos.stream()
                .filter(v -> Objects.equals(v.getOrgId(), sourceOrgId))
                .map(SysTenantOrgVo::getUserId)
                .findFirst()
                .orElse(null);
        if (Objects.isNull(sourceOrgUserId)) {
            // 该账号在源组织下不存在用户记录 → 无权限
            return Sets.newHashSet();
        }
        // 用源组织下的真实 user_id 查询该人在源组织下的角色绑定
        Set<Long> roleIds = userRoleService.getRoleIdsByUserIdAndOrgId(sourceOrgUserId, sourceOrgId);
        if (CollUtil.isEmpty(roleIds)) {
            return Sets.newHashSet();
        }
        // 查询角色详情（含 roleType，用于 getCurrentUserAuthScopeUser 内部判断总经理角色）
        List<SysRole> roles = sysRoleMapper.getAllRoleByIds(new ArrayList<>(roleIds));
        if (CollUtil.isEmpty(roles)) {
            return Sets.newHashSet();
        }
        // 构造源组织上下文的用户副本，使 getCurrentUserAuthScopeUser 内部按 sourceOrgId 筛选角色并计算数据范围
        List<CurrUserRoleRespVo> sourceOrgRoles = roles.stream().map(role -> {
            CurrUserRoleRespVo vo = new CurrUserRoleRespVo();
            vo.setRoleId(role.getRoleId());
            vo.setRoleName(role.getRoleName());
            vo.setRoleType(role.getRoleType());
            vo.setOrgId(role.getOrgId());
            return vo;
        }).collect(Collectors.toList());
        SecurityUserInfo userForSourceOrg = new SecurityUserInfo();
        BeanUtil.copyProperties(user, userForSourceOrg);
        // 使用源组织下的真实 user_id，避免 getUserScopeByDataPermission 内部按原 user_id 查询本人数据出错
        userForSourceOrg.setUserId(sourceOrgUserId);
        userForSourceOrg.setOrgId(sourceOrgId);
        userForSourceOrg.setRoleList(sourceOrgRoles);
        userForSourceOrg.setIsTenantAdmin(Boolean.FALSE);
        // 自调用进入 getCurrentUserAuthScopeUser：Spring AOP 自调用不走代理，@Cacheable 不会生效，避免缓存串组织
        // 内部会判断 isOrgGeneralManager()（源组织总经理返回 {0}）并按 user.getOrgId() 过滤角色
        return getCurrentUserAuthScopeUser(userForSourceOrg, menuKey);
    }

    /**
     * 查询当前人在某菜单的数据权限范围(待办事项专用，如无例外权限则仅自己)
     *
     * @param user   当前登录人
     * @param menuId 菜单id
     * @return 该用户在该菜单下的权限范围
     */
    @Cacheable(cacheNames = "user:scope:auth", key = "#user.userId+\".\"+#menuId", sync = true)
    public Set<Long> getCurrentUserAuthScopeByMenu(SecurityUserInfo user, Long menuId) {
        if (Objects.isNull(user) || Objects.isNull(user.getUserId()) || user.getIsTenantAdmin()) {
            return Sets.newHashSet();
        }
        // 查询当前登录人拥有的所有角色
        List<Long> roleIds = user.getRoleList().stream()
                .filter(role -> Objects.equals(role.getOrgId(), user.getOrgId()))
                .map(CurrUserRoleRespVo::getRoleId).toList();
        if (CollUtil.isEmpty(roleIds)) {
            log.error("!the user not has role! userId = {}, orgId = {}", user.getUserId(), user.getOrgId());
            throw new ServiceException(CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        }
        // 如果是总经理权限 快速短路
        if (user.isOrgGeneralManager()) {
            List<Long> allUserIds = sysUserQueryService.getOrgUserIds(user.getOrgId());
            allUserIds.add(CommonConstants.SYSTEM_BY);
            return Sets.newHashSet(allUserIds);
        }
        // 查询当前人当前菜单或者页签的数据权限范围
        List<SysRoleDataPermission> dataPermissions = Lists.newArrayList();
        // 优先查询例外权限
        if (ObjectUtil.isNotEmpty(menuId)) {
            // 菜单、页签数据权限优先级高于角色数据权限
            dataPermissions = getRolePermissionByRoleIdsAndMenuId(roleIds, menuId);
        }
        // 例外权限为空则查询角色数据权限
        if (CollUtil.isEmpty(dataPermissions)) {
            dataPermissions = this.getRolePermissionByRoleIds(roleIds);
        }
        // 获取当前菜单是否可以看到 系统制单
        Boolean currentUserHasSystemShow = Boolean.TRUE;
        if (ObjectUtil.isNull(menuId)) {
            currentUserHasSystemShow = sysRoleMenuService.currentUserHasSystemShow(roleIds, menuId);
        }
        // 查询该用户对应的所有角色下该菜单的数据权限设置信息
        Set<Long> userScopeByDataPermission = getUserScopeByDataPermission(user, dataPermissions, currentUserHasSystemShow);
        if (userScopeByDataPermission.contains(NumberConstants.LONG_ZERO)) {
            List<Long> allUserIds = sysUserQueryService.getOrgUserIds(user.getOrgId());
            if (CollUtil.isNotEmpty(allUserIds)) {
                allUserIds.add(CommonConstants.SYSTEM_BY);
            }
            return Sets.newHashSet(allUserIds);
        }
        return userScopeByDataPermission;
    }


    private Set<Long> getUserScopeByDataPermission(SecurityUserInfo user,
                                                   List<SysRoleDataPermission> dataPermissions,
                                                   Boolean currentUserHasSystemShow) {
        // 如果是总经理权限 直接返回最大权限标识0
        if (user.isOrgGeneralManager()) {
            return Sets.newHashSet(NumberConstants.LONG_ZERO);
        }
        if (CollUtil.isEmpty(dataPermissions)) {
            // 如果用户未配置数据权限 默认仅自己 + 系统制单
            if (Boolean.TRUE.equals(currentUserHasSystemShow)) {
                return Sets.newHashSet(CommonConstants.SYSTEM_BY, user.getUserId());
            } else {
                return Sets.newHashSet(user.getUserId());
            }
        }
        Set<Integer> permissionTypes = dataPermissions.stream()
                .map(SysRoleDataPermission::getDataScopeType).collect(Collectors.toSet());
        // 判断数据权限类型是否有效
        for (Integer permissionType : permissionTypes) {
            DataScopeEnum scopeEnum = DataScopeEnum.getEnumByKey(permissionType);
            if (Objects.isNull(scopeEnum)) {
                throw new ServiceException(CommonErrorCode.MENU_PERMISSION_CONFIGURATION_ERROR);
            }
        }

        // 如果包含全部权限时 直接返回最大权限标识0 最大权限说明不受权限控制
        if (permissionTypes.contains(DataScopeEnum.ALL.getKey())) {
            return Sets.newHashSet(NumberConstants.LONG_ZERO);
        }
        Long currentOrgId = user.getOrgId();
        Long currentUserId = user.getUserId();
        // 默认系统制单 + 本人
        Set<Long> resultSet = Sets.newHashSet(CommonConstants.SYSTEM_BY, user.getUserId());

        // 全部下属员工
        if (permissionTypes.contains(DataScopeEnum.ALL_WITH_UNDERLING.getKey())) {
            resultSet.addAll(userAuthScopeService.getScopeAllWithSub(currentOrgId, currentUserId));
        } else {
            // 分管员工及下属 + 直属员工及下属
            if (permissionTypes.contains(DataScopeEnum.LEADER_WITH_UNDERLING.getKey())) {
                resultSet.addAll(userAuthScopeService.getScopeAsLeaderWithSub(currentOrgId, currentUserId));
            } else {
                // 分管员工及下属
                if (permissionTypes.contains(DataScopeEnum.CHARGE_LEADER_WITH_UNDERLING.getKey())) {
                    resultSet.addAll(userAuthScopeService.getScopeAsChargeLeaderWithSub(currentOrgId, currentUserId));
                }
                // 直属员工及下属
                if (permissionTypes.contains(DataScopeEnum.DIRECTION_LEADER_WITH_UNDERLING.getKey())) {
                    resultSet.addAll(userAuthScopeService.getScopeAsDirectionLeaderWithSub(currentOrgId, currentUserId));
                }
            }
            // 所在部门以及下属部门的所有人员id
            if (permissionTypes.contains(DataScopeEnum.DEPT_WITH_SUB.getKey())) {
                resultSet.addAll(userAuthScopeService.getDeptAndSubDeptUserIds(currentOrgId, currentUserId));
            } else if (permissionTypes.contains(DataScopeEnum.DEPT.getKey())) {
                // 所在部门的所有人员id
                resultSet.addAll(deptService.getDeptUserIdsByUserId(currentOrgId, currentUserId));
            }
            // 主管部门及子部门
            if (permissionTypes.contains(DataScopeEnum.DIRECTION_LEADER_DEPT_WITH_SUB.getKey())) {
                resultSet.addAll(userAuthScopeService.getUserScopeAsDeptLeaderAndSubDept(currentOrgId, currentUserId));
            } else if (permissionTypes.contains(DataScopeEnum.DIRECTION_LEADER_DEPT.getKey())) {
                // 主管部门
                resultSet.addAll(userAuthScopeService.getScopeAsDeptLeader(currentOrgId, currentUserId));
            }
        }
        // 自定义
        if (permissionTypes.contains(DataScopeEnum.CUSTOM.getKey())) {
            resultSet.addAll(getCustomUserIds(dataPermissions));
        }
        if (Boolean.FALSE.equals(currentUserHasSystemShow)) {
            resultSet.remove(CommonConstants.SYSTEM_BY);
        }
        return resultSet;
    }


    /**
     * 自定义数据权限范围
     *
     * @param dataPermissions 数据权限
     * @return userIdSet
     */
    private Set<Long> getCustomUserIds(List<SysRoleDataPermission> dataPermissions) {
        List<Long> permissionIds = dataPermissions.stream().map(SysRoleDataPermission::getPermissionId).toList();
        List<SysRoleDataPermissionCustom> permissionCustoms =
                roleDataPermissionCustomService.getByPermissionIds(permissionIds);

        Set<Long> resultSet = Sets.newHashSet();
        // 查询自定义数据权限
        if (CollUtil.isEmpty(permissionCustoms)) {
            return resultSet;
        }
        Map<Integer, List<SysRoleDataPermissionCustom>> cutomMap =
                permissionCustoms.stream().collect(Collectors.groupingBy(SysRoleDataPermissionCustom::getObjType));
        // 如果包含部门 需要查询所有部门下所有成员id
        if (cutomMap.containsKey(DataScopeCustomTypeEnum.DEPT.getKey())) {
            List<SysRoleDataPermissionCustom> deptCustoms = cutomMap.get(DataScopeCustomTypeEnum.DEPT.getKey());
            // 所有部门id
            List<Long> deptIds = Lists.newArrayList();
            deptCustoms.forEach(dept ->
                    deptIds.addAll(CollUtil.toList(dept.getObjIds().
                            split(StrPool.COMMA)).stream().map(Long::valueOf).toList()));
            resultSet.addAll(deptService.getUserIdsByDeptIds(deptIds));
        }
        if (cutomMap.containsKey(DataScopeCustomTypeEnum.PERSON.getKey())) {
            List<SysRoleDataPermissionCustom> personCustoms = cutomMap.get(DataScopeCustomTypeEnum.PERSON.getKey());
            personCustoms.forEach(person ->
                    resultSet.addAll(CollUtil.toList(person.getObjIds().
                            split(StrPool.COMMA)).stream().map(Long::valueOf).toList()));
        }
        return resultSet;
    }


    /**
     * 复制数据权限
     *
     * @param fromId 源角色
     * @param toList 目标角色
     */
    @Transactional(rollbackFor = Exception.class)
    public void copyList(Long fromId, List<SysRole> toList) {
        // 查询内置角色对应的所有数据权限
        List<SysRoleDataPermission> buildInRolePermissions = baseMapper.listAllByRole(fromId);
        if (CollUtil.isEmpty(buildInRolePermissions)) {
            log.warn("buildInRolePermissions is empty fromId = {} toList = {}", fromId, toList);
            return;
        }
        Set<SysRoleDataPermission> toDpList = Sets.newHashSet();
        for (SysRoleDataPermission dp : buildInRolePermissions) {
            for (SysRole r : toList) {
                SysRoleDataPermission ndp = new SysRoleDataPermission();
                ndp.setPermissionId(IdWorker.getId());
                ndp.setRoleId(r.getRoleId());
                ndp.setDataScopeType(dp.getDataScopeType());
                ndp.setTenantId(r.getTenantId());
                toDpList.add(ndp);
            }
        }
        // 删除
        baseMapper.deleteByRoles(toList.stream().map(SysRole::getRoleId).toList());
        // 添加
        saveBatch(toDpList);
    }


    /**
     * 获取用户和部门权限范围
     */
    public SysAuthUserAndDeptVo getUserAndDeptScope() {
        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> userIds = getCurrentUserAuthScopeUserIds(user);
        SysAuthUserAndDeptVo userAndDeptVo = new SysAuthUserAndDeptVo();
        if (CollUtil.isNotEmpty(userIds)) {
            userAndDeptVo.setDeptList(Lists.newArrayList(userDeptService.getDeptByUserIds(userIds)));
            userAndDeptVo.setUserList(sysUserQueryService.getUserByIds(ListUtil.toList(userIds)));
        }
        return userAndDeptVo;
    }

}

