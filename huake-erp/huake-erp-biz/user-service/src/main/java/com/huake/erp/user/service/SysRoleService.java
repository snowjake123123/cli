package com.huake.erp.user.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.DataScopeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.UserErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.base.vo.GroupCountVo;
import com.huake.erp.model.system.vo.req.SysMenuPermissionCopyReq;
import com.huake.erp.model.system.vo.req.SysRoleAuthVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysRoleDeptMapper;
import com.huake.erp.user.dao.SysRoleMapper;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysRoleDataPermission;
import com.huake.erp.user.entity.SysRoleDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserRole;
import com.huake.erp.user.enums.RoleTypeEnum;
import com.huake.erp.user.util.UserMessagePushUtil;
import com.huake.erp.user.vo.req.SysRoleReqVo;
import com.huake.erp.user.vo.req.SysRoleUpsertVo;
import com.huake.erp.user.vo.req.SysRoleUserVo;
import com.huake.erp.user.vo.resp.SysRoleMenuForSetting;
import com.huake.erp.user.vo.resp.SysRoleVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 针对表【sys_role(角色信息表)】的数据库操作Service实现
 *
 * @author admin
 * @since 2022-10-31
 */
@Slf4j
@Service
public class SysRoleService extends ServiceImpl<SysRoleMapper, SysRole> {

    @Resource
    private SysRoleMenuService roleMenuService;

    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;

    @Resource
    private SysRoleMenuDataPermissionService roleMenuDataPermissionService;
    @Resource
    private SysUserService userService;
    @Resource
    private SysUserRoleService userRoleService;
    @Resource
    private SysRoleFieldService sysRoleFieldService;
    @Resource
    private SysRoleEditFieldService sysRoleEditFieldService;
    @Resource
    private SysMenuPermissionService menuPermissionService;
    @Resource
    private SysRoleMapper roleMapper;
    @Resource
    private SysRoleDeptMapper roleDeptMapper;

    /**
     * 查询角色列表 不查询租户管理员
     *
     * @param req 查询条件
     * @return #{@link SysRoleVo}
     */
    public Page<SysRoleVo> listRole(SysRoleReqVo req) {
        Page<SysRole> page = new Page<>(req.getPageNum(), req.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();

        if (CollUtil.isEmpty(req.getOrgIdList()) && Objects.nonNull(req.getOrgId())) {
            req.setOrgIdList(CollUtil.toList(req.getOrgId()));
        }
        if (CollUtil.isEmpty(req.getOrgIdList()) && Boolean.FALSE.equals(user.getIsTenantAdmin())) {
            // 非租户管理员，设置查询组织ID
            req.setOrgIdList(CollUtil.toList(user.getOrgId()));
        }
        req.setTenantId(user.getTenantId());

        // 先分页查询角色ID列表
        Page<Long> roleIdPage = baseMapper.pageRoleIds(req, page);
        List<Long> roleIds = roleIdPage.getRecords();

        if (CollUtil.isEmpty(roleIds)) {
            return new Page<>(req.getPageNum(), req.getPageSize(), roleIdPage.getTotal());
        }

        // 根据角色ID列表查询完整信息
        List<SysRoleVo> records = baseMapper.listRoleByIds(roleIds);

        // 设置分页信息
        Page<SysRoleVo> rsPage = new Page<>(req.getPageNum(), req.getPageSize(), roleIdPage.getTotal());
        rsPage.setRecords(records);

        // 处理部门信息和枚举转换
        handleRoleDetails(records);

        return rsPage;
    }

    private void handleRoleDetails(List<SysRoleVo> records) {
        Set<Long> roleIds = records.stream().map(SysRoleVo::getRoleId).collect(Collectors.toSet());
        List<SysRoleVo> depts = baseMapper.getDeptByRoleIds(roleIds);
        Map<Long, SysRoleVo> deptRoleMap = depts.stream().collect(Collectors.toMap(SysRoleVo::getRoleId, Function.identity()));

        // 使用Iterator遍历，安全删除元素
        Iterator<SysRoleVo> iterator = records.iterator();
        while (iterator.hasNext()) {
            SysRoleVo sysRole = iterator.next();

            sysRole.setRoleTypeName(RoleTypeEnum.getName(sysRole.getRoleType()));
            sysRole.setRoleStatusName(EnableDisableEnum.parseValue(sysRole.getRoleStatus()).getDescription());

            if (Objects.equals(sysRole.getRoleType(), RoleTypeEnum.GENERAL_MANAGER.getRoleType())
                    || Objects.equals(sysRole.getRoleType(), RoleTypeEnum.TENANT_SUPER_ROLE.getRoleType())) {
                sysRole.setDataScopeType(DataScopeEnum.ALL.getKey());

                // 如果需要根据dataScopeTypes过滤，在这里处理
                // 注意：这个逻辑可能需要调整，因为现在是在查询后过滤
            }

            // 设置部门列表
            if (deptRoleMap.containsKey(sysRole.getRoleId())) {
                sysRole.setDeptList(deptRoleMap.get(sysRole.getRoleId()).getDeptList());
            } else {
                sysRole.setDeptList(new ArrayList<>());
            }
        }
    }


    /**
     * 查询当前用户组织的角色列表
     *
     * @return SysRole 数据集
     */
    public List<SysRole> queryRoleByCurOrgId(Long orgId, SysRoleReqVo pageVo) {
        if (Objects.isNull(orgId)) {
            SecurityUserInfo sysUser = SecurityUtil.getUser();
            orgId = sysUser.getOrgId();
        }
        return roleMapper.queryRoleByCurOrgId(orgId, pageVo);
    }


    /**
     * 查询角色详情
     *
     * @param roleId 角色id
     * @return SysRoleVo
     */
    public SysRoleVo getDetail(Long roleId) {
        SysRoleVo sysRole = baseMapper.getDetail(roleId);
        if (sysRole == null) {
            throw new ServiceException(UserErrorCode.ROLE_NOT_EXISTS);
        }
        if (Objects.equals(NormalDeleteEnum.DELETED.getKey(), sysRole.getDeleteFlag())) {
            throw new ServiceException(UserErrorCode.ROLE_BE_DELETED);
        }
        sysRole.setRoleTypeName(RoleTypeEnum.getName(sysRole.getRoleType()));
        sysRole.setRoleStatusName(EnableDisableEnum.parseValue(sysRole.getRoleStatus()).getDescription());
        return sysRole;
    }


    /**
     * 新增角色
     *
     * @param vo 角色信息
     * @return SysRoleVo 用戶角色
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"role", "menu"}, allEntries = true)
    public SysRoleVo saveRole(SysRoleUpsertVo vo) {
        if (Objects.isNull(vo.getRoleId())) {
            // 新增
            return insertRole(vo);
        } else {
            // 修改
            return updateRole(vo);
        }
    }

    /**
     * 新增角色
     *
     * @param vo 角色信息
     * @return SysRoleVo
     */
    @Transactional(rollbackFor = Exception.class)
    public SysRoleVo insertRole(SysRoleUpsertVo vo) {
        boolean nameUnique = checkRoleName(vo.getRoleName(), vo.getOrgId());
        if (!nameUnique) {
            throw new ServiceException(AdminErrorCode.ROLE_NAME_EXIST);
        }
        SysRole sysRole = new SysRole();
        BeanUtil.copyProperties(vo, sysRole);
        long id = IdWorker.getId();
        sysRole.setRoleId(id);
        sysRole.setRoleCode(RoleTypeEnum.NORMAL_ROLE.getRoleCode());
        sysRole.setRoleType(RoleTypeEnum.NORMAL_ROLE.getRoleType());
        if (Boolean.TRUE.equals(SecurityUtil.getUser().getIsTenantAdmin())) {
            sysRole.setCreateBy(CommonConstants.TENANT_CREATE_BY);
        }
        baseMapper.insert(sysRole);
        // 保存角色和部门关联关系
        if (CollUtil.isNotEmpty(vo.getDeptIds())) {
            List<SysRoleDept> list = Lists.newArrayList();
            vo.getDeptIds().forEach(deptId -> {
                SysRoleDept roleDept = new SysRoleDept();
                roleDept.setOrgId(sysRole.getOrgId());
                roleDept.setTenantId(sysRole.getTenantId());
                roleDept.setRoleId(sysRole.getRoleId());
                roleDept.setDeptId(deptId);
                list.add(roleDept);
            });
            roleDeptMapper.insertRoleDept(list);
        }
        // 复制内置角色的权限数据
        initBuildInRolePermission(sysRole, vo.getBuildInRoleId());
        return baseMapper.getDetail(id);
    }

    /**
     * 复制内置角色的权限数据
     *
     * @param sysRole       角色信息
     * @param buildInRoleId 内置角色ID
     */
    private void initBuildInRolePermission(SysRole sysRole, Long buildInRoleId) {
        if (Objects.isNull(buildInRoleId)) {
            return;
        }
        SysMenuPermissionCopyReq req = new SysMenuPermissionCopyReq();
        req.setFromRoleId(buildInRoleId);
        req.setToRoleId(sysRole.getRoleId());
        menuPermissionService.copy(req);
        roleMenuService.refreshUserPermissionKey(sysRole.getRoleId());
    }


    /**
     * 修改角色
     *
     * @param vo 角色信息
     * @return SysRoleVo
     */
    @Transactional(rollbackFor = Exception.class)
    public SysRoleVo updateRole(SysRoleUpsertVo vo) {
        SysRoleVo roleVo = baseMapper.getDetail(vo.getRoleId());
        if (Objects.isNull(roleVo)) {
            throw new ServiceException(AdminErrorCode.ROLE_NOT_EXIST);
        }
        if (Objects.equals(roleVo.getRoleType(), RoleTypeEnum.TENANT_SUPER_ROLE.getRoleType())
                || Objects.equals(roleVo.getRoleType(), RoleTypeEnum.GENERAL_MANAGER.getRoleType())) {
            throw new ServiceException(AdminErrorCode.ROLE_SUPPER_ADMIN_FORBID_UPDATE);
        }
        if (!roleVo.getRoleName().equalsIgnoreCase(vo.getRoleName())) {
            // 校验角色是否重名
            boolean nameUnique = checkRoleName(vo.getRoleName(), vo.getOrgId());
            if (!nameUnique) {
                throw new ServiceException(AdminErrorCode.ROLE_NAME_EXIST);
            }
            roleVo.setRoleName(vo.getRoleName());
        }
        roleVo.setRemarks(vo.getRemarks());
        SysRole role = BeanUtil.copyProperties(roleVo, SysRole.class);
        int updated = baseMapper.updateById(role);
        // 保存角色和部门关联关系
        if (updated > 0) {
            List<SysRoleDept> list = Lists.newArrayList();
            vo.getDeptIds().forEach(deptId -> {
                SysRoleDept roleDept = new SysRoleDept();
                roleDept.setOrgId(role.getOrgId());
                roleDept.setTenantId(role.getTenantId());
                roleDept.setRoleId(role.getRoleId());
                roleDept.setDeptId(deptId);
                list.add(roleDept);
            });
            roleDeptMapper.deleteRoleDept(Lists.newArrayList(role.getRoleId()));
            if (CollUtil.isNotEmpty(list)) {
                roleDeptMapper.insertRoleDept(list);
            }
        }
        return baseMapper.getDetail(vo.getRoleId());
    }

    /**
     * 逻辑批量删除角色
     *
     * @param idList 角色ids
     * @return count
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"role", "user"}, allEntries = true)
    public Integer deleteRole(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            throw new ServiceException(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        List<SysRole> roles = listByIds(idList);
        if (CollUtil.isEmpty(roles) || !ObjectUtil.equals(idList.size(), roles.size())) {
            throw new ServiceException(AdminErrorCode.ROLE_NOT_EXIST);
        }
        if (roles.stream().anyMatch(n -> n.getRoleType()
                .equals(RoleTypeEnum.TENANT_SUPER_ROLE.getRoleType()))
                || roles.stream().anyMatch(n -> n.getRoleType().equals(RoleTypeEnum.GENERAL_MANAGER.getRoleType()))) {
            throw new ServiceException(AdminErrorCode.ROLE_SUPPER_ADMIN_FORBID_DEL);
        }
        if (roles.stream().anyMatch(n -> n.getRoleType()
                .equals(RoleTypeEnum.GENERAL_MANAGER.getRoleType()))) {
            throw new ServiceException(AdminErrorCode.ROLE_SUPPER_ADMIN_FORBID_DEL);
        }
        //判断删除角色是否关联用户，如果有，不能删除
        if (hasRelationUser(idList)) {
            throw new ServiceException(AdminErrorCode.ROLE_HAS_ASSOCIATED_USERS_CANNOT_BE_DELETED);
        }

        // 删除角色的菜单权限
        roleMenuService.deleteRoleMenu(idList);
        // 删除角色的字段权限
        sysRoleFieldService.deleteAll(idList);
        // 删除角色和部门关系
        roleDeptMapper.deleteRoleDept(idList);
        // 删除角色菜单-字段展示配置
        sysRoleEditFieldService.deleteAll(idList);
        // 逻辑删除角色
        return baseMapper.updateRoleStatus(idList);
    }


    /**
     * 判断角色有无已启用的关联用户
     *
     * @param roleIds 角色ids
     * @return boolean
     */
    public boolean hasRelationEnableUser(List<Long> roleIds) {
        return userRoleService.getBaseMapper().selectEnableUserCount(roleIds) > 0;
    }
    /**
     * 判断角色有无关联用户
     *
     * @param roleIds 角色ids
     * @return boolean
     */
    /**
     * 判断角色有无关联用户
     *
     * @param roleIds 角色ids
     * @return boolean
     */
    public boolean hasRelationUser(List<Long> roleIds) {
        return userRoleService.getBaseMapper().selectCount(new LambdaQueryWrapper<SysUserRole>()
                .in(SysUserRole::getRoleId, roleIds)
                .eq(SysUserRole::getTenantId, SecurityUtil.getUser().getTenantId())) > 0;
    }

    /**
     * 角色启用|禁用
     *
     * @param reqVo 启用vo
     * @return count
     */
    @CacheEvict(cacheNames = {"role", "user"}, allEntries = true)
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        List<Long> idList = reqVo.getIdList();
        Integer status = reqVo.getStatus();
        BaseResult<Integer> result = checkDisable(reqVo);
        if (!result.isSuccess()) {
            return result;
        }
        if (status.equals(EnableDisableEnum.DISABLE.getValue())) {
            //juese禁用后，其关联的已禁用用户，切断关联关系；
            //删除已禁用用户关联
            List<SysUser> users = userRoleService.getBaseMapper().getUsersByRoleIds(reqVo.getIdList());
            if (CollUtil.isNotEmpty(users)) {
                List<Long> userIdList = users.stream().filter(user ->
                        Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())).map(SysUser::getUserId).toList();
                if (CollUtil.isNotEmpty(userIdList)) {
                    userRoleService.remove(new LambdaQueryWrapper<SysUserRole>()
                            .in(SysUserRole::getUserId, userIdList)
                            .in(SysUserRole::getRoleId, reqVo.getIdList()));
                }
            }
        }
        return BaseResult.ofSuccess(baseMapper.enableOrDisable(idList, status));
    }

    public BaseResult<Integer> checkDisable(EnableOrDisableReqVo reqVo) {
        List<Long> idList = reqVo.getIdList();
        Integer status = reqVo.getStatus();
        if (Boolean.FALSE.equals(EnableDisableEnum.checkValue(status))) {
            throw new ServiceException(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }
        List<SysRole> sysRoles = listByIds(idList);
        if (CollUtil.isEmpty(sysRoles)) {
            throw new ServiceException(UserErrorCode.ROLE_NOT_EXISTS);
        }
        // 禁用时判断有无关联用户 存在关联用户的角色不能禁用
        if (Objects.equals(status, EnableDisableEnum.DISABLE.getValue())) {
            if (sysRoles.stream().anyMatch(n -> n.getRoleType().equals(RoleTypeEnum.TENANT_SUPER_ROLE.getRoleType())
                    || n.getRoleType().equals(RoleTypeEnum.GENERAL_MANAGER.getRoleType()))) {
                throw new ServiceException(AdminErrorCode.ROLE_SUPPER_ADMIN_FORBID_DISABLE);
            }
            if (hasRelationEnableUser(idList)) {
                throw new ServiceException(AdminErrorCode.ROLE_QUOTE_USER);
            }
        } else if (Objects.equals(status, EnableDisableEnum.ENABLE.getValue())) {
            // 角色启用时，校验所属部门是否正常，若不正常，则提示：请完善角色信息！
            List<SysRoleDept> roleDepts = roleDeptMapper.selectList(new LambdaQueryWrapper<SysRoleDept>()
                    .in(SysRoleDept::getRoleId, idList));
            if (CollUtil.isEmpty(roleDepts)) {
                return BaseResult.ofFail(AdminErrorCode.ROLE_NOT_COMPLETE);
            }
            Set<Long> deptIds = roleDepts.stream().map(SysRoleDept::getDeptId).collect(Collectors.toSet());
            Set<SysDept> depts = roleDeptMapper.getDeptByRoleIds(idList.stream().collect(Collectors.toSet()));
            if (deptIds.size() != depts.size() || depts.stream().anyMatch(dept -> Objects.equals(dept.getDeptStatus(),
                    EnableDisableEnum.DISABLE.getValue())
                    || Objects.equals(dept.getDeleteFlag(), NormalDeleteEnum.DELETED.getValue()))) {
                return BaseResult.ofFail(AdminErrorCode.ROLE_NOT_COMPLETE);
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 角色添加关联用户
     *
     * @param userVo 参数
     * @return count
     */
    @CacheEvict(cacheNames = {"menu", "user"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public Integer relationUserRole(SysRoleUserVo userVo) {
        SysRole sysRole = baseMapper.selectById(userVo.getRoleId());
        if (sysRole == null) {
            throw new ServiceException(UserErrorCode.ROLE_NOT_EXISTS);
        }
        if (Objects.equals(NormalDeleteEnum.DELETED.getKey(), sysRole.getDeleteFlag())) {
            throw new ServiceException(UserErrorCode.ROLE_BE_DELETED);
        }
        if (Objects.equals(sysRole.getRoleType(), RoleTypeEnum.TENANT_SUPER_ROLE.getRoleType())
                && CollUtil.isNotEmpty(userVo.getUserIds())) {
            throw new ServiceException(AdminErrorCode.ROLE_SUPPER_ADMIN_FORBID_RELATE_USER);
        }
        if (Objects.equals(sysRole.getRoleType(), RoleTypeEnum.GENERAL_MANAGER.getRoleType())
                && CollUtil.isNotEmpty(userVo.getUserIds())) {
            if (userVo.getUserIds().size() > 1) {
                throw new ServiceException(AdminErrorCode.GENERAL_MANAGER_FORBID_RELATE_USER);
            }
            List<SysUserRole> generalManagerRoleUser = userRoleService.getListByRole(CollUtil.toList(sysRole.getRoleId()), sysRole.getTenantId());
            if (CollUtil.isNotEmpty(generalManagerRoleUser) && generalManagerRoleUser.size() > 1) {
                throw new ServiceException(AdminErrorCode.GENERAL_MANAGER_FORBID_RELATE_USER);
            }
        }
        // 先删除该角色所有用户关联关系
        LambdaQueryWrapper<SysUserRole> wrapper = new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getRoleId, userVo.getRoleId());
        List<SysUserRole> sysUserRoles = userRoleService.getBaseMapper().selectList(wrapper);

        userRoleService.getBaseMapper().delete(wrapper);

        //绑定新的角色与用户
        int count = 0;
        if (CollUtil.isNotEmpty(userVo.getUserIds())) {
            count = userService.batchSaveUserRole(userVo.getRoleId(),
                    userVo.getUserIds(), SecurityUtil.getUser().getTenantId());
        }
        Set<Long> userIds = CollUtil.newHashSet();
        if (CollUtil.isNotEmpty(sysUserRoles)) {
            List<Long> delUserIds = new ArrayList<>(sysUserRoles.stream().map(SysUserRole::getUserId).toList());
            delUserIds.removeIf(n -> userVo.getUserIds().contains(n));
            delUserIds.forEach(userId -> {
                SysUser user = userService.getById(userId);
                Set<Long> roleIdsByUserIdAndOrgId = userRoleService.getRoleIdsByUserIdAndOrgId(userId, sysRole.getOrgId());
                if (CollUtil.isEmpty(roleIdsByUserIdAndOrgId)) {
                    throw new ServiceException(AdminErrorCode.USER_NO_ROLE_ON_ORG_CONNOT_OPERATE, user.getRealName());
                }
            });
            userIds.addAll(delUserIds);
        }
        if (CollUtil.isNotEmpty(userVo.getUserIds())) {
            userIds.addAll(userVo.getUserIds());
        }
        if (CollUtil.isNotEmpty(userIds)) {
            List<SysUser> users = userService.listByIds(userIds);

            if (CollUtil.isNotEmpty(users)) {
                Map<String, Object> refreshMap = new HashMap<>();
                for (SysUser user : users) {
                    String key = SecCacheKey.REFRESH_AUTH + user.getUserId();
                    Object isRefresh = RedisUtil.strGet(key);
                    if (Objects.nonNull(isRefresh) && (Objects.equals(isRefresh, NumberConstants.ONE)
                            || Objects.equals(user.getOrgId(), sysRole.getOrgId()))) {
                        continue;
                    }
                    refreshMap.put(key, NumberConstants.ONE);
                }
                RedisUtil.batchSetWithExpire(refreshMap, 1800L);
                UserMessagePushUtil.userRefreshPushMessage(userIds, sysRole.getOrgId(), sysRole.getTenantId());
            }
        }
        return count;
    }

    /**
     * 校验角色名称是否存在
     *
     * @param roleName 角色名
     * @param orgId    组织机构ID
     * @return 有重复的返回false, 没有重复的返回true
     */
    private boolean checkRoleName(String roleName, Long orgId) {
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleName, roleName)
                .eq(SysRole::getOrgId, orgId));
        if (count > 0) {
            log.error(AdminErrorCode.ROLE_NAME_EXIST.getMessage() + roleName);
            return false;
        }
        return true;
    }


    /**
     * 查询角色授权
     *
     * @param roleId 角色id
     * @return SysRoleMenuForSetting
     */
    public SysRoleMenuForSetting listRoleMenu(Long roleId) {
        SysRoleVo sysRole = baseMapper.getDetail(roleId);
        if (sysRole == null) {
            throw new ServiceException(UserErrorCode.ROLE_NOT_EXISTS);
        }
        SysRoleMenuForSetting menuVo = new SysRoleMenuForSetting();
        List<Long> ownerMenus = roleMenuService.getByRoleId(roleId);
        menuVo.setRoleId(roleId);
        menuVo.setRoleName(sysRole.getRoleName());
        menuVo.setOwnerMenus(ownerMenus);
        menuVo.setOrgId(sysRole.getOrgId());
        // 查询不需要展示的 系统制单菜单
        List<Long> unSelectedSystemShowMenus = roleMenuService.getUnSelectedSystemShowMenus(roleId);
        menuVo.setUnSelectedSystemShowMenus(unSelectedSystemShowMenus);

        // 查询角色数据权限
        SysRoleDataPermission dataPermission;
        if (sysRole.getRoleType().equals(RoleTypeEnum.TENANT_SUPER_ROLE.getRoleType())
                || sysRole.getRoleType().equals(RoleTypeEnum.GENERAL_MANAGER.getRoleType())) {
            dataPermission = new SysRoleDataPermission();
            dataPermission.setDataScopeType(DataScopeEnum.ALL.getKey());
            dataPermission.setRoleId(roleId);
            dataPermission.setTenantId(sysRole.getTenantId());
            dataPermission.setRoleName(sysRole.getRoleName());
        } else {
            dataPermission = roleDataPermissionService.queryRoleMenuPermission(roleId);
        }
        menuVo.setDataPermission(dataPermission);
        menuVo.setMenuDataPermissionList(roleMenuDataPermissionService.listAllByRoleId(roleId));
        return menuVo;
    }

    /**
     * 查询角色授权 - 含下级角色权限
     *
     * @param roleIdList 角色id
     * @return SysRoleMenuForSetting
     */
    public List<Long> listAllRoleMenuWithExtends(List<Long> roleIdList) {
        // 查询角色
        List<SysRoleVo> roleList = baseMapper.getRoleList(roleIdList);
        if (CollUtil.isEmpty(roleList)) {
            return new ArrayList<>();
        }
        // 查询所有角色
        List<Long> idList = roleList.stream().map(SysRoleVo::getRoleId).toList();

        // 查询权限
        return roleMenuService.getMenuIdsByRoleIds(idList);
    }


    /**
     * 保存角色菜单关系
     *
     * @param roleAuthVo 角色菜单
     * @return count
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"role", "menu", "user"}, allEntries = true)
    public BaseResult<Integer> saveRoleMenu(SysRoleAuthVo roleAuthVo) {
        SysRole role = roleMapper.selectById(roleAuthVo.getRoleId());
        if (role == null) {
            throw new ServiceException(AdminErrorCode.ROLE_NOT_EXIST);
        }
        if (Objects.equals(RoleTypeEnum.GENERAL_MANAGER.getRoleType(), role.getRoleType())
                || Objects.equals(RoleTypeEnum.TENANT_SUPER_ROLE.getRoleType(), role.getRoleType())) {
            throw new ServiceException(AdminErrorCode.ROLE_SUPPER_ADMIN_FORBID_AUTH);
        }
        roleMenuService.deleteRoleMenu(CollUtil.newArrayList(roleAuthVo.getRoleId()));
        roleMenuService.insertRoleMenu(roleAuthVo);
        // 保存角色数据权限
        return roleDataPermissionService.saveRoleDataPermission(roleAuthVo);
    }


    /**
     * 修改角色内置角色
     *
     * @param roleId        角色ID
     * @param buildInRoleId 内置角色ID
     * @return boo
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"role", "menu", "user"}, allEntries = true)
    public BaseResult<Boolean> changeBuildInRole(Long roleId, Long buildInRoleId) {
        SysRole sysRole = baseMapper.selectById(roleId);
        if (sysRole == null) {
            throw new ServiceException(UserErrorCode.ROLE_NOT_EXISTS);
        }
        if (Objects.equals(NormalDeleteEnum.DELETED.getKey(), sysRole.getDeleteFlag())) {
            throw new ServiceException(UserErrorCode.ROLE_BE_DELETED);
        }
        if (Objects.equals(RoleTypeEnum.GENERAL_MANAGER.getRoleType(), sysRole.getRoleType())
                || Objects.equals(RoleTypeEnum.TENANT_SUPER_ROLE.getRoleType(), sysRole.getRoleType())) {
            throw new ServiceException(AdminErrorCode.ROLE_SUPPER_ADMIN_FORBID_RELATE_BUILD_ROLE);
        }
        sysRole.setBuildInRoleId(buildInRoleId);
        baseMapper.updateById(sysRole);
        this.initBuildInRolePermission(sysRole, buildInRoleId);
        return BaseResult.ofSuccess();
    }

    /**
     * 校验角色信息
     * <p>
     * 总经理只能存在一个用户需要进行判断
     *
     * @param orgId   组织id
     * @param roleIds 角色id
     * @param userIds 用户id集合
     * @return 是否有误
     */
    public BaseResult<Object> checkRoleIds(Long orgId, List<Long> roleIds, List<Long> userIds) {
        if (CollUtil.isEmpty(roleIds) || Objects.isNull(orgId)) {
            return null;
        }
        // 角色数据校验
        List<SysRole> roles = listByIds(roleIds).stream()
                .filter(role -> Objects.equals(role.getOrgId(), orgId)).toList();

        if (roles.stream()
                .anyMatch(role -> Objects.equals(RoleTypeEnum.GENERAL_MANAGER.getRoleType(), role.getRoleType()))) {
            // 总经理 已有的用户已经超过了1个
            if (userIds.size() > NumberConstants.ONE) {
                return BaseResult.ofFail(AdminErrorCode.GENERAL_MANAGER_FORBID_RELATE_USER);
            }

            SysRole sysRole = roles.stream()
                    .filter(role -> Objects.equals(RoleTypeEnum.GENERAL_MANAGER.getRoleType(), role.getRoleType()))
                    .findFirst().get();
            // 获取总经理数据
            List<SysUserRole> generalManagerRoleUser =
                    userRoleService.getListByRole(CollUtil.toList(sysRole.getRoleId()), sysRole.getTenantId());
            if (generalManagerRoleUser.stream().anyMatch(userRole -> !userIds.contains(userRole.getUserId()))
                    && generalManagerRoleUser.size() == NumberConstants.ONE) {
                return BaseResult.ofFail(AdminErrorCode.GENERAL_MANAGER_FORBID_RELATE_USER);
            }

        }

        if (CollUtil.isEmpty(roles) || roles.size() != roleIds.size()) {
            return BaseResult.ofFail(AdminErrorCode.ROLE_ALL_NOT_EXIST);
        }
        return null;
    }

    /**
     * 批量更新用户角色
     *
     * @param userIds  用户id
     * @param roleIds  角色id
     * @param orgId    组织id
     * @param tenantId 租户ID
     */
    public void updateBatchUserRole(List<Long> userIds, List<Long> roleIds, Long orgId, Long tenantId) {
        if (CollUtil.isEmpty(userIds) || CollUtil.isEmpty(roleIds) || Objects.isNull(orgId)) {
            return;
        }
        // 删除用户角色
        userRoleService.deleteUsersDept(userIds, Collections.singletonList(orgId));

        // 批量新增用户角色
        List<SysUserRole> insertBatch = new ArrayList<>();
        for (Long roleId : roleIds) {
            for (Long userId : userIds) {
                SysUserRole userRole = new SysUserRole();
                userRole.setUserId(userId);
                userRole.setRoleId(roleId);
                userRole.setTenantId(tenantId);
                insertBatch.add(userRole);
            }
        }
        if (CollUtil.isNotEmpty(insertBatch)) {
            userRoleService.saveBatch(insertBatch);
        }
    }

    public List<GroupCountVo> userCount(List<Long> roleIds) {
        return baseMapper.userCount(roleIds);
    }

    public int batchInsertRole(List<SysRole> roleList) {
        return baseMapper.batchInsertRole(roleList);
    }

    public SysRole getRoleByCode(String roleCode, Long orgId, Long tenantId) {
        return baseMapper.getRoleByCode(roleCode, orgId, tenantId);
    }

    public List<SysRole> getAllRoleByIds(List<Long> roleIds) {
        return baseMapper.getAllRoleByIds(roleIds);
    }
}




