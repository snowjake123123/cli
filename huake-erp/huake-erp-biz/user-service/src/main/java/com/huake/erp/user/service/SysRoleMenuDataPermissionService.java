package com.huake.erp.user.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.DataScopeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.dao.SysRoleMenuDataPermissionMapper;
import com.huake.erp.user.entity.SysRoleDataPermissionCustom;
import com.huake.erp.user.entity.SysRoleMenuDataPermission;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 角色菜单数据权限关系表(SysRoleDataPermission)表服务实现类
 *
 * @author sunxk
 * @since 2023-07-03
 */
@Slf4j
@Service
public class SysRoleMenuDataPermissionService extends ServiceImpl<SysRoleMenuDataPermissionMapper, SysRoleMenuDataPermission> {


    @Resource
    private SysRoleDataPermissionCustomService roleDataPermissionCustomService;

    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;


    public List<SysRoleMenuDataPermission> listAllByRoleId(Long roleId) {
        return baseMapper.listAllByRoleId(roleId);
    }

    public SysRoleMenuDataPermission getByRoleIdAndMenuId(Long roleId, Long menuId) {
        SysRoleMenuDataPermission menuDataPermission = baseMapper.getByRoleIdAndMenuId(roleId, menuId);
        if (Objects.nonNull(menuDataPermission)) {
            roleDataPermissionService.dealCustomDataPermission(menuDataPermission);
        }
        return menuDataPermission;
    }


    /**
     * 保存角色菜单数据权限
     *
     * @param menuDataPermission 角色菜单数据权限对象
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"role", "menu", "user"}, allEntries = true)
    public BaseResult<SysRoleMenuDataPermission> saveRoleMenuPermission(SysRoleMenuDataPermission menuDataPermission) {
        // 保存角色菜单数据权限
        DataScopeEnum scopeEnum = DataScopeEnum.getEnumByKey(menuDataPermission.getDataScopeType());
        if (Objects.isNull(scopeEnum)) {
            if (menuDataPermission.getPermissionId() != null) {
                removeById(menuDataPermission.getPermissionId());
            }
        } else {
            super.saveOrUpdate(menuDataPermission);
        }
        roleDataPermissionCustomService.deleteByPermissionId(menuDataPermission.getPermissionId());
        if (DataScopeEnum.CUSTOM.getKey().equals(menuDataPermission.getDataScopeType())) {
            // 保存自定义授权信息
            List<SysRoleDataPermissionCustom> customs = menuDataPermission.getCustoms();
            Long tenantId = SecurityUtil.getUser().getTenantId();
            customs.forEach(custom -> {
                custom.setPermissionId(menuDataPermission.getPermissionId());
                custom.setTenantId(tenantId);
            });
            roleDataPermissionCustomService.saveBatch(customs);
        }
        return BaseResult.ofSuccess(menuDataPermission);
    }

}

