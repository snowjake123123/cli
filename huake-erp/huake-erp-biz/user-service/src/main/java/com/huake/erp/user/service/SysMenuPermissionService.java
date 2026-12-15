package com.huake.erp.user.service;

import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.system.vo.req.SysMenuPermissionCopyReq;
import com.huake.erp.user.entity.SysBuildInRole;
import com.huake.erp.user.entity.SysRole;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 租户：菜单-权限
 *
 * @author wangkai
 * @since 2023-06-28
 */
@Service("sysMenuPermissionService")
public class SysMenuPermissionService {
    @Resource
    private SysRoleService sysRoleService;
    @Resource
    private SysBuildInRoleService buildInRoleService;
    @Resource
    private SysRoleMenuService sysRoleMenuService;
    @Resource
    private SysRoleDataPermissionService sysRoleDataPermissionService;

    /**
     * 权限-复制
     *
     * @param req 保存入参
     */
    @Transactional(rollbackFor = Exception.class)
    public void copy(SysMenuPermissionCopyReq req) {
        // 查询来源角色的所属组织
        SysBuildInRole buildInRole = buildInRoleService.getBaseMapper().selectById(req.getFromRoleId());
        if (Objects.isNull(buildInRole)) {
            throw new ServiceException(AdminErrorCode.BUILT_IN_ROLE_DOES_NOT_EXIST_SO_REPLICATION_FAILS);
        }
        // 校验目标角色是否与来源角色同组织
        SysRole sysRole = sysRoleService.getBaseMapper().selectById(req.getToRoleId());
        if (Objects.isNull(sysRole)) {
            throw new ServiceException(AdminErrorCode.TARGET_ROLE_DOES_NOT_EXIST);
        }
        List<SysRole> toList = Lists.newArrayList(sysRole);
        // 复制菜单权限
        sysRoleMenuService.copyList(req.getFromRoleId(), toList);
        // 复制字段权限
//        sysRoleFieldService.copyList(req.getFromRoleId(), toList);
        // 复制数据权限
        sysRoleDataPermissionService.copyList(req.getFromRoleId(), toList);
    }

}

