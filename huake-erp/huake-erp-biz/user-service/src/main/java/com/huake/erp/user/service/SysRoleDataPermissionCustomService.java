package com.huake.erp.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.user.dao.SysRoleDataPermissionCustomMapper;
import com.huake.erp.user.entity.SysRoleDataPermissionCustom;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 角色菜单数据权限自定义关系表(SysRoleDataPermissionCustom)表服务实现类
 *
 * @author sunxk
 * @since 2023-07-03
 */
@Service
public class SysRoleDataPermissionCustomService
        extends ServiceImpl<SysRoleDataPermissionCustomMapper, SysRoleDataPermissionCustom> {

    @Resource
    private SysRoleDataPermissionCustomMapper roleDataPermissionCustomMapper;


    /**
     * 查询角色菜单数据权限授权
     *
     * @param permissionId 数据权限id
     * @return #{@link SysRoleDataPermissionCustom}
     */
    public List<SysRoleDataPermissionCustom> getByPermissionId(Long permissionId) {
        LambdaQueryWrapper<SysRoleDataPermissionCustom> lqw = new LambdaQueryWrapper<>();
        lqw.eq(SysRoleDataPermissionCustom::getPermissionId, permissionId);
        return roleDataPermissionCustomMapper.selectList(lqw);
    }

    /**
     * 查询角色菜单数据权限授权
     *
     * @param permissionIds 数据权限id
     * @return #{@link SysRoleDataPermissionCustom}
     */
    public List<SysRoleDataPermissionCustom> getByPermissionIds(List<Long> permissionIds) {
        LambdaQueryWrapper<SysRoleDataPermissionCustom> lqw = new LambdaQueryWrapper<>();
        lqw.in(SysRoleDataPermissionCustom::getPermissionId, permissionIds);
        return roleDataPermissionCustomMapper.selectList(lqw);
    }

    /**
     * 根据数据权限id删除授权
     *
     * @param permissionId 数据权限id
     */
    public void deleteByPermissionId(Long permissionId) {
        LambdaUpdateWrapper<SysRoleDataPermissionCustom> luq = new LambdaUpdateWrapper<>();
        luq.eq(SysRoleDataPermissionCustom::getPermissionId, permissionId);
        roleDataPermissionCustomMapper.delete(luq);
    }


}

