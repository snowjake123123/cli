package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.system.entity.SysRoleEditField;
import com.huake.erp.model.system.vo.req.SysRoleFieldSaveReq;
import com.huake.erp.user.dao.SysRoleEditFieldMapper;
import com.huake.erp.user.entity.SysRole;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 租户：菜单-字段展示配置表，在该表配置的字段为展示的字段(SysTenantFieldHide)表服务实现类
 *
 * @author wangkai
 * @since 2023-06-28
 */
@Service("sysRoleEditFieldService")
public class SysRoleEditFieldService extends ServiceImpl<SysRoleEditFieldMapper, SysRoleEditField> {

    /**
     * 保存角色字段编辑权限
     *
     * @param role 角色
     * @param req  入参
     */
    @Transactional(rollbackFor = Exception.class)
    public void save(SysRole role, SysRoleFieldSaveReq req) {
        // 可编辑的字段
        List<SysRoleEditField> exists = baseMapper.selectList(new LambdaQueryWrapper<SysRoleEditField>()
                .eq(SysRoleEditField::getRoleId, req.getRoleId()));
        List<Long> existsIdList = exists.stream()
                .map(SysRoleEditField::getFieldId)
                .toList();

        List<Long> fieldList = req.getSchemeList().stream()
                .flatMap(v -> v.getEditFieldIdList().stream())
                .toList();

        // 删除可编辑字段
        List<Long> deleteFieldIdList = CollUtil.subtractToList(existsIdList, fieldList);
        if (CollUtil.isNotEmpty(deleteFieldIdList)) {
            baseMapper.delete(new LambdaQueryWrapper<SysRoleEditField>()
                    .eq(SysRoleEditField::getRoleId, req.getRoleId())
                    .in(SysRoleEditField::getFieldId, deleteFieldIdList));
        }
        // 新增可编辑字段
        List<Long> insertFieldIdList = CollUtil.subtractToList(fieldList, existsIdList);
        if (CollUtil.isNotEmpty(insertFieldIdList)) {
            List<SysRoleEditField> insertList = new ArrayList<>();
            req.getSchemeList().forEach(s ->
                    CollUtil.intersection(s.getEditFieldIdList(), insertFieldIdList).forEach(fid -> {
                        SysRoleEditField f = new SysRoleEditField();
                        f.setId(IdWorker.getId());
                        f.setFieldId(fid);
                        f.setRoleId(req.getRoleId());
                        f.setOrgId(role.getOrgId());
                        f.setTenantId(role.getTenantId());
                        insertList.add(f);
                    })
            );
            saveBatch(insertList);
        }
    }

    /**
     * 删除角色的配置
     *
     * @param fieldId 字段ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long fieldId) {
        baseMapper.delete(new LambdaQueryWrapper<SysRoleEditField>()
                .eq(SysRoleEditField::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(SysRoleEditField::getFieldId, fieldId));
    }

    /**
     * 删除角色的配置
     *
     * @param roleIdList 角色ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteAll(List<Long> roleIdList) {
        baseMapper.deleteByRoles(roleIdList);
    }
}

