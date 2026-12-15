package com.huake.erp.user.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.core.toolkit.StringPool;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.MenuBtnTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.model.node.ForestNodeMerger;
import com.huake.erp.model.base.model.node.TreeNode;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.MenuTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysMenuMapper;
import com.huake.erp.user.entity.SysMenu;
import com.huake.erp.user.vo.resp.CurrUserRoleRespVo;
import com.huake.erp.user.vo.resp.SysMenuPageVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 菜单权限表
 *
 * @author admin
 * @since 2022-10-31
 */
@Slf4j
@Service
public class SysMenuService extends ServiceImpl<SysMenuMapper, SysMenu> {

    @Resource
    private SysRoleService sysRoleService;
    @Resource
    private SysUserMenuService sysUserMenuService;
    @Resource
    private MessageSource messageSource;

    /**
     * 查询租户菜单权限
     *
     * @return 菜单
     */
    @Cacheable(cacheNames = "menu:tenantMenuList",
            unless = "#result == null || #result?.size() == 0")
    public List<SysMenuPageVo> getTenantMenuList() {
        return baseMapper.getTenantMenuList(SecurityUtil.getUser().getTenantId());
    }

    /**
     * 查询用户可配置菜单
     *
     * @return 菜单
     */
    public List<SysMenuPageVo> getUserMenuList() {
        List<SysMenuPageVo> menuList = getTenantMenuList();
        SecurityUserInfo user = SecurityUtil.getUser();
        if (!user.getIsTenantAdmin() && !user.isOrgGeneralManager()) {
            // 非超级管理员、非租户管理员、非组织管理员时，仅返回拥有权限的菜单
            List<CurrUserRoleRespVo> roleList = user.getRoleList();
            Set<Long> menus = new HashSet<>(sysRoleService.listAllRoleMenuWithExtends(
                    roleList.stream().map(CurrUserRoleRespVo::getRoleId).toList()));
            // 合并用户自定义菜单（sys_user_menu），如跟单自动授权的菜单
            menus.addAll(sysUserMenuService.getMenuByUserId(user.getUserId()));
            menuList = menuList.stream().filter(m -> menus.contains(m.getMenuId())).collect(Collectors.toList());
        }
        // 按父菜单分组
        Map<Long, List<SysMenuPageVo>> childMap = menuList.stream().collect(Collectors.groupingBy(SysMenuPageVo::getParentId));

        // 筛选出拥有按钮的菜单/页签
        List<SysMenuPageVo> btnList = menuList.stream().filter(m -> {
            if (Objects.equals(MenuTypeEnum.TYPE_MENU.getValue(), m.getMenuType()) || Objects.equals(MenuTypeEnum.TYPE_TAB.getValue(), m.getMenuType())) {
                return childMap.containsKey(m.getMenuId())
                        && childMap.get(m.getMenuId()).stream()
                        .anyMatch(c -> Objects.equals(MenuTypeEnum.TYPE_BUTTON.getValue(), c.getMenuType()));
            }
            return false;
        }).toList();

        // 遍历菜单/页签
        for (SysMenuPageVo menu : btnList) {
            // 获取按钮类型
            Set<Integer> btnTypes = getBtnTypes(menu, childMap);
            // 根据按钮类型生成虚拟按钮类型 基础/高级/限制
            for (MenuBtnTypeEnum btnTypeEnum : MenuBtnTypeEnum.values()) {
                if (!btnTypes.contains(btnTypeEnum.getValue())) {
                    continue;
                }
                SysMenuPageVo btnTypeGroup = BeanUtil.copyProperties(menu, SysMenuPageVo.class);
                btnTypeGroup.setMenuId(IdWorker.getId());
                btnTypeGroup.setMenuType(MenuTypeEnum.TYPE_BUTTON.getValue());
                btnTypeGroup.setBtnType(btnTypeEnum.getValue());
                btnTypeGroup.setMenuName(btnTypeEnum.getDescription());
                btnTypeGroup.setPermission(btnTypeEnum.getPermission());
                btnTypeGroup.setParentId(menu.getMenuId());
                menuList.add(btnTypeGroup);
            }
            // 遍历处理当前菜单下的所有按钮/按钮组
            for (SysMenuPageVo btn : childMap.get(menu.getMenuId())) {
                // 处理按钮的逻辑
                processBtn(btn, null, menuList, childMap);
            }
        }
        // 将按钮类型为-1的菜单/页签从列表中移除
        for (int i = menuList.size() - 1; i >= 0; i--) {
            if (Objects.equals(-1, menuList.get(i).getBtnType())) {
                menuList.remove(i);
            }
        }
        return menuList;
    }

    /**
     * 处理按钮的逻辑
     *
     * @param btn      按钮对象
     * @param btnGroup 按钮组对象
     * @param menuList 菜单列表
     * @param childMap 子按钮映射表
     */
    public void processBtn(SysMenuPageVo btn, SysMenuPageVo btnGroup, List<SysMenuPageVo> menuList, Map<Long, List<SysMenuPageVo>> childMap) {
        // 如果按钮类型不是按钮，则直接返回
        if (!Objects.equals(MenuTypeEnum.TYPE_BUTTON.getValue(), btn.getMenuType())) {
            return;
        }

        // 如果按钮组对象不为空，则执行以下逻辑
        if (Objects.nonNull(btnGroup)) {
            btnGroup.setBtnType(-1);
            // 如果菜单列表中不存在与按钮组信息相同的按钮，则创建新的按钮组对象，并添加到菜单列表中
            if (menuList.stream().noneMatch(m -> Objects.equals(m.getRealId(), btnGroup.getMenuId()) && Objects.equals(m.getBtnType(), btn.getBtnType()))) {
                SysMenuPageVo vtGroup = BeanUtil.copyProperties(btnGroup, SysMenuPageVo.class);
                vtGroup.setMenuId(IdWorker.getId());
                vtGroup.setBtnType(btn.getBtnType());
                menuList.stream().filter(m -> Objects.equals(m.getRealId(), vtGroup.getParentId()) && Objects.equals(m.getBtnType(), btn.getBtnType()))
                        .forEach(m -> vtGroup.setParentId(m.getMenuId()));
                menuList.add(vtGroup);
            }
        }

        // 如果childMap中存在按钮的menuId，则表示当前为按钮组
        if (childMap.containsKey(btn.getMenuId())) {
            // 遍历按钮组的子按钮，对每个子按钮调用processBtn方法进行递归处理
            for (SysMenuPageVo subBtn : childMap.get(btn.getMenuId())) {
                processBtn(subBtn, btn, menuList, childMap);
            }
            return;
        }

        // 当前为按钮
        // 如果按钮的btnType为空，则设置其默认值
        if (Objects.isNull(btn.getBtnType())) {
            btn.setBtnType(MenuBtnTypeEnum.ONE.getValue());
        }

        // 更改按钮的父级菜单Id指向到虚拟类型组
        menuList.stream().filter(m -> Objects.equals(m.getRealId(), btn.getParentId())
                && Objects.equals(m.getBtnType(), btn.getBtnType())).forEach(m -> btn.setParentId(m.getMenuId()));
    }


    /**
     * 获取按钮类型集合
     *
     * @param menu     系统菜单对象
     * @param childMap 子菜单映射表
     * @return 按钮类型集合
     */
    public Set<Integer> getBtnTypes(SysMenuPageVo menu, Map<Long, List<SysMenuPageVo>> childMap) {
        Set<Integer> btnTypes = new HashSet<>();
        List<SysMenuPageVo> btnList = childMap.get(menu.getMenuId());

        // 遍历按钮列表
        for (SysMenuPageVo btn : btnList) {
            // 如果没有子按钮，表示当前为按钮，不是按钮组
            if (!childMap.containsKey(btn.getMenuId())) {
                // 如果按钮类型为空， 设置默认按钮类型=基础功能
                if (Objects.isNull(btn.getBtnType())) {
                    btn.setBtnType(MenuBtnTypeEnum.ONE.getValue());
                }
                // 将按钮类型添加到按钮类型集合中
                btnTypes.add(btn.getBtnType());
            } else {
                // 如果有子按钮，表示当前为按钮组，则递归获取按钮组的按钮类型集合
                btnTypes.addAll(getBtnTypes(btn, childMap));
            }
        }
        return btnTypes;
    }


    /**
     * 分页查询所有数据
     */
    @Cacheable(cacheNames = "menu:listMenu", unless = "#result.data == null || #result.data?.size() == 0")
    public BaseResult<List<SysMenu>> listMenu() {
        return BaseResult.ofSuccess(baseMapper.selectMenuList());
    }

    /**
     * 查询所有可配置字段方案的菜单
     */
//    @Cacheable(cacheNames = "menu:SchemeMenu", keyGenerator = "userIdSimpleKeyGenerator",
//            unless = "#result.data == null || #result.data?.size() == 0")
    public BaseResult<List<SysMenu>> findAllListForScheme() {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 获取租户菜单id
        List<SysMenu> menus = baseMapper.findTenantMenus(user.getTenantId());
        if (CollUtil.isEmpty(menus)) {
            return BaseResult.ofSuccess(Lists.newArrayList());
        }
        // 过滤菜单
        List<SysMenu> filterMenus = menus.stream()
                .filter(m -> ObjectUtils.isNotNull(m) && m.getMenuType() != MenuTypeEnum.TYPE_BUTTON.getValue())
                .filter(m -> Objects.nonNull(m.getIsFieldConfig()) && m.getIsFieldConfig())
                .filter(m -> Objects.equals(m.getDeleteFlag(), NormalDeleteEnum.NORMAL.getKey()))
                .toList();

        // 过滤菜单的父级菜单id
        Set<Long> menuIdList = new HashSet<>();
        for (SysMenu filterMenu : filterMenus) {
            menuIdList.add(filterMenu.getMenuId());
            Set<Long> parentIds = Arrays.stream(filterMenu.getParentIds().split(StringPool.COMMA))
                    .map(Long::valueOf).collect(Collectors.toSet());
            menuIdList.addAll(parentIds);
        }
        List<SysMenu> result = menus.stream()
                .filter(m -> ObjectUtils.isNotNull(m) && menuIdList.contains(m.getMenuId()))
                .collect(Collectors.toList());
        // 国际化处理
        applyMenuNameI18n(result);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 应用菜单名称国际化处理
     *
     * @param menus 菜单列表
     */
    private void applyMenuNameI18n(List<SysMenu> menus) {
        if (menus == null || menus.isEmpty()) {
            return;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        for (SysMenu menu : menus) {
            if (menu != null && menu.getMenuId() != null && menu.getMenuName() != null) {
                String key = "menu." + menu.getMenuId();
                String i18nName = messageSource.getMessage(key, null, menu.getMenuName(), locale);
                menu.setMenuName(i18nName);
            }
        }
    }


    /**
     * 菜单树
     */
    @Cacheable(cacheNames = "menu:getMenuTree",
            unless = "#result.data == null || #result.data?.size() == 0")
    public BaseResult<List<TreeNode>> getMenuTree() {
        return BaseResult.ofSuccess(menuTree());
    }

    /**
     * 查询菜单树
     */
    public List<TreeNode> menuTree() {
        return ForestNodeMerger.merge(baseMapper.menuTree());
    }


    /**
     * 查询单个菜单
     *
     * @param menuId
     * @return
     */
    public BaseResult<SysMenu> getMenuById(Long menuId) {
        SysMenu sysMenu = getById(menuId);
        if (sysMenu == null) {
            return BaseResult.ofFail(AdminErrorCode.MENU_NOT_EXIST);
        }
        return BaseResult.ofSuccess(sysMenu);
    }

    @Cacheable(cacheNames = "menu:user:permission",
            unless = "#result == null || #result == \"\"")
    public String getUserPermissionStr(Long userId, Long tenantId, Long orgId, String s) {
        return baseMapper.getUserPermissionStr(userId, tenantId, orgId, s);
    }

    @Cacheable(cacheNames = "menu:user:permission:list",
            unless = "#result == null || #result == \"\"")
    public List<String> getUserPermissionList(Long userId, Long tenantId, Long orgId, String s) {
        return baseMapper.getUserPermissionList(userId, tenantId, orgId, s);
    }

    @Cacheable(cacheNames = "menu:permission:parentId",
            unless = "#result == null || #result == \"\"")
    public String getUserPermissionStrByParentId(Long userId, Long tenantId, Long orgId, List<Long> parentIds) {
        return baseMapper.getUserPermissionStrByParentId(userId, tenantId, orgId, parentIds);
    }

    @Cacheable(cacheNames = "menu:permission:parentId:list",
            unless = "#result == null || #result == \"\"")
    public List<String> getUserPermissionListByParentId(Long userId, Long tenantId, Long orgId, List<Long> parentIds) {
        return baseMapper.getUserPermissionListByParentId(userId, tenantId, orgId, parentIds);
    }

    /**
     * @return 待办页签
     * @description 待办页签
     */
    @Cacheable(cacheNames = "menu:todo",
            unless = "#result?.size() == 0")
    public List<SysMenu> selectToDoList() {
        return list(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .likeRight(SysMenu::getPermission, "work:todo:"));
    }

}




