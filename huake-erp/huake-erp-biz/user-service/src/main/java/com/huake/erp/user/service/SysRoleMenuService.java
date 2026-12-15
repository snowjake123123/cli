package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.constants.PermissionPrefixConstants;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysRoleMenuMapper;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysRoleMenu;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.util.UserMessagePushUtil;
import com.huake.erp.user.vo.resp.SysMenuPageVo;
import com.huake.erp.user.vo.resp.SysRoleMenuVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 角色菜单关系 Service
 *
 * @author admin
 * @since 2022-10-31
 */
@Slf4j
@Service
public class SysRoleMenuService extends ServiceImpl<SysRoleMenuMapper, SysRoleMenu> {

    @Resource
    private SysBuildInRoleService buildInRoleService;
    @Resource
    private SysMenuService sysMenuService;
    @Resource
    private SysUserRoleService userRoleService;
    @Resource
    private SysUserService userService;
    @Resource
    private SysRoleService roleService;

    public void refreshUserPermissionKey(Long roleId) {
        //查询角色改动波及到的用户关系
        List<SysUser> users = userService.listByRoleIds(CollUtil.toList(roleId));
        if (CollUtil.isEmpty(users)) {
            return;
        }
        //查询角色信息
        SysRole role = roleService.getById(roleId);
        if (Objects.isNull(role)) {
            return;
        }
        users = users.stream().filter(u -> Objects.equals(u.getOrgId(), role.getOrgId())).toList();
        if (CollUtil.isEmpty(users)) {
            return;
        }
        Map<String, Object> refreshMap = new HashMap<>();
        //获取用户id
        List<Long> userIds = users.stream().map(SysUser::getUserId).toList();
        for (SysUser user : users) {
            if (Objects.isNull(user)) {
                continue;
            }
            String key = SecCacheKey.REFRESH_AUTH + user.getUserId();
            Object isRefresh = RedisUtil.strGet(key);
            if (Objects.nonNull(isRefresh) && (Objects.equals(isRefresh, NumberConstants.ONE))) {
                continue;
            }
            refreshMap.put(key, NumberConstants.ONE);
        }
        RedisUtil.batchSetWithExpire(refreshMap, 1800L);
        UserMessagePushUtil.userRefreshPushMessage(userIds, role.getOrgId(), role.getTenantId());
    }

    /**
     * 新增用户与角色关系
     *
     * @param role 角色
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertRoleMenu(SysRoleMenuVo role) {
        List<Long> unSelectedSystemShowMenus = role.getUnSelectedSystemShowMenus();
        Set<SysRoleMenu> list = new HashSet<>();
        Set<String> rmSet = new HashSet<>();
        for (Long menuId : role.getHasMenus()) {
            String rmStr = role.getRoleId() + ":" + menuId;
            if (!rmSet.contains(rmStr)) {
                SysRoleMenu rm = new SysRoleMenu();
                rm.setRoleId(role.getRoleId());
                rm.setMenuId(menuId);
                if (CollUtil.isNotEmpty(unSelectedSystemShowMenus) && unSelectedSystemShowMenus.contains(menuId)) {
                    rm.setIsSystemCreatedShow(Boolean.FALSE);
                }
                list.add(rm);
                rmSet.add(rmStr);
            }
        }
        if (CollUtil.isNotEmpty(list)) {
            CollUtil.split(list, 500).forEach(v -> baseMapper.batchInsertRoleMenu(v));
        }
        // 更新用户与角色关系
        // 根据角色id查询对应的用户
        refreshUserPermissionKey(role.getRoleId());
    }


    /**
     * 刪除菜单与角色关系
     *
     * @param roleIds 角色id列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteRoleMenu(List<Long> roleIds) {
        baseMapper.deleteByRoleIds(roleIds);
    }

    /**
     * 查询角色拥有的菜单ID
     *
     * @param roleId 角色ID
     * @return 菜单id
     */
    public List<Long> getByRoleId(Long roleId) {
        return baseMapper.getByRoleId(roleId);
    }

    /**
     * 批量查询角色拥有的菜单ID
     *
     * @param roleIdList 角色ID
     * @return 菜单id
     */
    public List<Long> getMenuIdsByRoleIds(Collection<Long> roleIdList) {
        return baseMapper.getMenuIdsByRoleIds(roleIdList);
    }


    /**
     * 根据用户ID获取用户当前组织下所有的角色菜单ID列表
     *
     * @param userId 用户ID
     * @param orgId  组织ID
     * @return 角色菜单ID列表
     */
    public List<Long> getUserAllRoleMenuIds(Long userId, Long orgId) {
        Set<Long> roleIds = userRoleService.getRoleIdsByUserIdAndOrgId(userId, orgId);
        if (CollUtil.isEmpty(roleIds)) {
            return Lists.newArrayList();
        }
        return getMenuIdsByRoleIds(roleIds);
    }


    /**
     * 复制菜单权限
     *
     * @param fromId     源角色
     * @param toRoleList 目标角色
     */
    @Transactional(rollbackFor = Exception.class)
    public void copyList(Long fromId, List<SysRole> toRoleList) {
        // 查询内置角色菜单ids
        List<Long> buildRoleMenuIds = buildInRoleService.getMenuIdByBuildInRoleId(fromId);
        if (CollUtil.isEmpty(buildRoleMenuIds)) {
            return;
        }
        // 查询租户版本内的菜单
        List<SysMenuPageVo> tenantMenuList = sysMenuService.getTenantMenuList();
        Set<Long> tenantMenuIds = tenantMenuList.stream().map(SysMenuPageVo::getMenuId).collect(Collectors.toSet());
        // 系统内置角色菜单权限和租户版本菜单权限内取去重后的交集
        Set<Long> menuIds = CollUtil.intersectionDistinct(tenantMenuIds, buildRoleMenuIds);
        if (CollUtil.isEmpty(menuIds)) {
            return;
        }
        Set<SysRoleMenu> toList = Sets.newHashSet();
        // 获取内置角色对应的菜单 是否设置了系统创建的不可显示
        List<Long> unSelectedSystemShowMenus = buildInRoleService.getUnSelectedSystemShowMenus(buildRoleMenuIds, fromId);
        menuIds.forEach(mid ->
                toRoleList.forEach(tr -> {
                    SysRoleMenu rm = new SysRoleMenu();
                    rm.setRoleId(tr.getRoleId());
                    rm.setMenuId(mid);
                    if (CollUtil.isNotEmpty(unSelectedSystemShowMenus) && unSelectedSystemShowMenus.contains(mid)) {
                        rm.setIsSystemCreatedShow(Boolean.FALSE);
                    }
                    rm.setTenantId(tr.getTenantId());
                    toList.add(rm);
                }));
        // 删除关联前的数据
        deleteRoleMenu(toRoleList.stream().map(SysRole::getRoleId).toList());
        baseMapper.batchInsertRoleMenu(toList);
    }


    public Set<Long> getPvMenuList(Long pvId) {
        return baseMapper.getMenusByPvId(pvId);
    }

    /**
     * 当前租户是否存在BOM菜单
     *
     * @return true/false true 存在 false 不存在
     */
    @Cacheable(cacheNames = "menu:permission:exists:bom")
    public boolean existsBomMenu() {
        return existsPermission(PermissionPrefixConstants.BOM_PAGE);
    }

    /**
     * 当前租户是否存在生产订单菜单
     *
     * @return true/false true 存在 false 不存在
     */
    @Cacheable(cacheNames = "menu:permission:exists:production:order")
    public boolean existsProductionOrderMenu() {
        return existsPermission(PermissionPrefixConstants.PRODUCTION_ORDER);
    }

    /**
     * 当前租户是否存在委外订单菜单
     *
     * @return true/false true 存在 false 不存在
     */
    @Cacheable(cacheNames = "menu:permission:exists:outsourcing:order")
    public boolean existsOutsourcingOrderMenu() {
        return existsPermission(PermissionPrefixConstants.OUTSOURCING_ORDER);
    }

    /**
     * 查询某个权限是否存在
     *
     * @param permission 权限标识
     * @return true/false true 存在 false 不存在
     */
    private boolean existsPermission(String permission) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return baseMapper.existsPermission(user.getTenantId(), permission);
    }

    public List<Long> getUnSelectedSystemShowMenus(Long roleId) {
        return baseMapper.getUnSelectedSystemShowMenus(roleId);
    }

    public Boolean currentUserHasSystemShow(List<Long> roleIds, Long aLong) {
        List<SysRoleMenu> sysRoleMenus = baseMapper.selectList(new LambdaQueryWrapper<>(SysRoleMenu.class)
                .in(SysRoleMenu::getRoleId, roleIds)
                .eq(SysRoleMenu::getMenuId, aLong));
        long count = sysRoleMenus.stream().filter(item -> item.getIsSystemCreatedShow() == Boolean.TRUE).count();
        if (count > 0) {
            return Boolean.TRUE;
        }
        return Boolean.FALSE;
    }
}




