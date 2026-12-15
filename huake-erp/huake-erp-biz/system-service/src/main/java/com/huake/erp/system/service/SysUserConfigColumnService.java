package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.system.entity.SysUserConfigColumn;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysUserConfigColumnMapper;
import com.huake.erp.user.service.SysUserRoleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author wangkai
 * @since 2023-07-26
 */
@Service("sysUserConfigColumnService")
public class SysUserConfigColumnService extends ServiceImpl<SysUserConfigColumnMapper, SysUserConfigColumn> {
    @Resource
    private SysUserRoleService sysUserRoleService;

    /**
     * 查询用户的字段权限配置
     *
     * @param menuId HttpServletRequest
     * @return list
     */
    public List<SysUserConfigColumn> listUserConfig(Long orgId, Long userId, Long menuId) {
        Set<Long> roleIdList = sysUserRoleService.getRoleIdsByUserIdAndOrgId(userId, orgId);
        return baseMapper.listUserConfig(orgId, menuId, userId, roleIdList, roleIdList.size());
    }

    /**
     * 保存用户配置
     *
     * @param list           配置数据
     * @param servletRequest HttpServletRequest
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveColumns(List<SysUserConfigColumn> list, HttpServletRequest servletRequest) {
        String menuId = servletRequest.getHeader(CommonConstants.MENU_KEY);
        if (CharSequenceUtil.isBlank(menuId)) {
            throw new ServiceException(AdminErrorCode.E16691);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 删除所有配置
        baseMapper.delete(new LambdaQueryWrapper<SysUserConfigColumn>()
                .eq(SysUserConfigColumn::getOrgId, user.getOrgId())
                .eq(SysUserConfigColumn::getUserId, user.getUserId())
                .eq(SysUserConfigColumn::getMenuId, Long.valueOf(menuId)));

        AtomicInteger sort = new AtomicInteger(1);
        // 保存所有配置
        list.forEach(c -> {
            c.setUserId(user.getUserId());
            c.setOrgId(user.getOrgId());
            c.setMenuId(Long.valueOf(menuId));
            c.setSort(sort.getAndIncrement());
        });
        if (CollUtil.isNotEmpty(list)) {
            baseMapper.batchInsertOrUpdate(list);
        }
    }

    /**
     * 删除用户配置
     *
     * @param fieldId 字段ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long fieldId) {
        baseMapper.delete(new LambdaQueryWrapper<SysUserConfigColumn>()
                .eq(SysUserConfigColumn::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(SysUserConfigColumn::getFieldId, fieldId));
    }
}
