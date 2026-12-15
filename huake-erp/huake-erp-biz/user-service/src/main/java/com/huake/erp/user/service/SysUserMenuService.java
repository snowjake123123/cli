package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysUserMenuMapper;
import com.huake.erp.user.entity.SysUserMenu;
import com.huake.erp.user.util.UserMessagePushUtil;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * 用户和菜单关联表(SysUserMenu)表服务实现类
 *
 * @author sunxk
 * @since 2023-12-11
 */
@Service
public class SysUserMenuService extends ServiceImpl<SysUserMenuMapper, SysUserMenu> {


    /**
     * 保存用户菜单
     *
     * @param userId          用户ID
     * @param subtractMenuIds 需要删除的菜单ID集合
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"menu", "user"}, allEntries = true)
    public void saveUserMenu(Long userId, Collection<Long> subtractMenuIds) {
        if (CollUtil.isEmpty(subtractMenuIds) || Objects.isNull(userId)) {
            return;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysUserMenu> saveList = CollUtil.newArrayList();
        subtractMenuIds.forEach(menuId -> {
            SysUserMenu userMenu = new SysUserMenu();
            userMenu.setUserId(userId);
            userMenu.setMenuId(menuId);
            userMenu.setOrgId(user.getOrgId());
            userMenu.setTenantId(user.getTenantId());
            saveList.add(userMenu);
        });
        baseMapper.deleteByUserIdAndOrgId(userId, Lists.newArrayList(user.getOrgId()));
        baseMapper.batchInsert(saveList);
        // 刷新用户登录缓存信息
        // 通知刷新权限
        UserMessagePushUtil.userRefreshPushMessage(CollUtil.newArrayList(user.getUserId()),
                user.getOrgId(), user.getTenantId());
    }


    /**
     * 删除用户菜单
     *
     * @param userIds 用户id集合
     * @param orgIds  组织id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteByUsersIdAndOrgId(List<Long> userIds, List<Long> orgIds) {
        if (CollUtil.isEmpty(userIds)) {
            return;
        }
        baseMapper.deleteByUserIdsAndOrgId(userIds, orgIds);
    }


    /**
     * 根据用户ID获取该用户所拥有的菜单列表
     *
     * @param userId 用户ID
     * @return 菜单列表
     */
    public List<Long> getMenuByUserId(Long userId) {
        LambdaQueryWrapper<SysUserMenu> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUserMenu::getUserId, userId);
        List<SysUserMenu> userMenus = baseMapper.selectList(queryWrapper);
        return userMenus.stream().map(SysUserMenu::getMenuId).toList();
    }
}

