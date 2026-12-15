package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysRoleField;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.entity.SysRuleFieldDefaultHiddle;
import com.huake.erp.model.system.vo.req.SysRoleFieldSaveReq;
import com.huake.erp.model.system.vo.req.SysRoleFieldVo;
import com.huake.erp.model.system.vo.resp.SysFieldSchemeModuleVo;
import com.huake.erp.model.system.vo.resp.SysFieldSchemeVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysRoleFieldMapper;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.enums.RoleTypeEnum;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 租户：菜单-字段展示配置表，在该表配置的字段为展示的字段(SysTenantFieldHide)表服务实现类
 *
 * @author wangkai
 * @since 2023-06-28
 */
@Service("sysRoleFieldService")
public class SysRoleFieldService extends ServiceImpl<SysRoleFieldMapper, SysRoleField> {
    @Resource
    private SysRoleService sysRoleService;
    @Resource
    private SysUserRoleService sysUserRoleService;
    @Resource
    private SysRoleEditFieldService sysRoleEditFieldService;

    @Resource
    private SysMenuService sysMenuService;

    /**
     * 查询角色的字段权限
     *
     * @param roleId 角色ID
     * @return 结果
     */
    public List<SysFieldSchemeVo> listRoleField(Long roleId, Long menuId) {
        // 查询组织
        SysRole role = sysRoleService.getDetail(roleId);
        return baseMapper.listRoleField(menuId, role.getOrgId(), roleId);
    }

    /**
     * 查询用户在指定方案的填写字段 - 新增/修改页面
     *
     * @return 结果
     */
    public List<SysFieldSchemeModuleVo> listWriteField(HttpServletRequest servletRequest) {
        String menuId = servletRequest.getHeader(CommonConstants.MENU_KEY);
        if (CharSequenceUtil.isBlank(menuId)) {
            return new ArrayList<>();
        }
        SysRuleBill bill = baseMapper.getBillByMenuId(Long.valueOf(menuId));
        if (Objects.isNull(bill)) {
            throw new ServiceException(AdminErrorCode.NO_ASSOCIATED_DOCUMENTS_ON_CURRENT_PAGE);
        }
        List<SysFieldSchemeModuleVo> list = baseMapper.listWriteField(
                SecurityUtil.getUser().getOrgId(),
                bill.getId());
        list.forEach(m -> {
            if (m.getFieldList() == null) {
                m.setFieldList(new ArrayList<>());
            } else {
                m.setFieldList(m.getFieldList().stream().filter(v -> v != null && v.getFieldId() != null).toList());
            }
        });
        if (CollUtil.isEmpty(list)) {
            return new ArrayList<>();
        }
        return list;
    }

    /**
     * 查询用户在指定方案的查看字段 - 详情页面
     *
     * @return 结果
     */
    public SysFieldSchemeVo listUserSchemeField(String schemeCode, HttpServletRequest servletRequest) {
        String menuId = servletRequest.getHeader(CommonConstants.MENU_KEY);
        if (CharSequenceUtil.isBlank(menuId)) {
            return null;
        }
        return listUserSchemeField(Long.valueOf(menuId), schemeCode);
    }

    /**
     * 查询当前用户在指定方案的查看字段：详情页面和新版打印取数共用（打印取数按单据详情的方案屏蔽看不到的字段）
     *
     * @param menuId     方案所属菜单 ID
     * @param schemeCode 方案编码，为空时取菜单下的查看方案
     * @return 能看到的字段，没有方案时为 null
     */
    public SysFieldSchemeVo listUserSchemeField(Long menuId, String schemeCode) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> roleIdList = sysUserRoleService.getRoleIdsByUserIdAndOrgId(user.getUserId(), user.getOrgId());
        if (CollUtil.isEmpty(roleIdList)) {
            return null;
        }
        List<SysRole> sysRoles = sysRoleService.listByIds(roleIdList);
        // 是否是总经理
        Boolean isGeneralManager = sysRoles.stream().anyMatch(role -> Objects.equals(role.getRoleType(), RoleTypeEnum.GENERAL_MANAGER.getRoleType()));
        List<SysFieldSchemeVo> list = baseMapper.listReadField(
                user.getOrgId(),
                menuId,
                user.getUserId(),
                roleIdList,
                roleIdList.size(),
                schemeCode, isGeneralManager);
        if (CollUtil.isEmpty(list)) {
            return null;
        }
        if (list.size() > 1) {
            throw new ServiceException(AdminErrorCode.DUPLICATE_PLAN_CODE_EXISTS);
        }
        return list.get(0);
    }

    /**
     * 保存角色字段权限
     *
     * @param req 保存入参
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> save(SysRoleFieldSaveReq req) {
        List<SysRoleFieldVo> schemes = req.getSchemeList();
        if (CollUtil.isEmpty(schemes)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        SysRole role = sysRoleService.getDetail(req.getRoleId());
        Long orgId = role.getOrgId();

        List<Long> fieldList = schemes.stream()
                .flatMap(v -> v.getFieldIdList().stream())
                .toList();

        List<Long> schemeIds = schemes.stream()
                .map(SysRoleFieldVo::getSchemeId)
                .toList();

        // 获取系统内置的隐藏字段
        List<SysRuleFieldDefaultHiddle> defaultHiddleList = new ArrayList<>();
        if (CollUtil.isNotEmpty(schemeIds)) {
            defaultHiddleList.addAll(baseMapper.selectHiddenFields(schemeIds));
        }

        // 已隐藏的字段
        List<SysRoleField> exists = baseMapper.selectList(new LambdaQueryWrapper<SysRoleField>()
                .eq(SysRoleField::getRoleId, req.getRoleId())
                .in(SysRoleField::getSchemeId, schemeIds));

        List<Long> existsIdList = exists.stream()
                .map(SysRoleField::getFieldId)
                .toList();


        // 如果存在已经设置的字段信息，全部置为显示
        if (CollUtil.isNotEmpty(existsIdList)) {
            LambdaUpdateWrapper<SysRoleField> updateAllWrapper = new LambdaUpdateWrapper<SysRoleField>()
                    .set(SysRoleField::getDisplay, true)
                    .eq(SysRoleField::getRoleId, req.getRoleId())
                    .in(SysRoleField::getFieldId, existsIdList);
            baseMapper.update(updateAllWrapper);
        }

        // 删除隐藏字段
        if (CollUtil.isNotEmpty(fieldList)) {
            LambdaUpdateWrapper<SysRoleField> updateWrapper = new LambdaUpdateWrapper<SysRoleField>()
                    .set(SysRoleField::getDisplay, false)
                    .eq(SysRoleField::getRoleId, req.getRoleId())
                    .in(SysRoleField::getFieldId, fieldList);
            baseMapper.update(updateWrapper);
        }

        // 新增隐藏字段
        List<Long> insertFieldIdList = CollUtil.subtractToList(fieldList, existsIdList);
        List<SysRoleField> insertList = new ArrayList<>();
        if (CollUtil.isNotEmpty(insertFieldIdList)) {
            schemes.forEach(s ->
                    CollUtil.intersection(s.getFieldIdList(), insertFieldIdList).forEach(fid -> {
                        SysRoleField f = new SysRoleField();
                        f.setSchemeId(s.getSchemeId());
                        f.setFieldId(fid);
                        f.setRoleId(req.getRoleId());
                        f.setOrgId(orgId);
                        insertList.add(f);
                    })
            );
        }

        // 系统内置隐藏字段
        for (SysRuleFieldDefaultHiddle sysRuleFieldDefaultHiddle : defaultHiddleList) {
            if (existsIdList.contains(sysRuleFieldDefaultHiddle.getFieldId()) || insertFieldIdList.contains(sysRuleFieldDefaultHiddle.getFieldId())) {
                continue;
            }
            SysRoleField f = new SysRoleField();
            f.setSchemeId(sysRuleFieldDefaultHiddle.getSchemeId());
            f.setFieldId(sysRuleFieldDefaultHiddle.getFieldId());
            f.setRoleId(req.getRoleId());
            f.setOrgId(orgId);
            f.setDisplay(true);
            insertList.add(f);
        }

        if (CollUtil.isNotEmpty(insertList)) {
            saveBatch(insertList);
        }

        sysRoleEditFieldService.save(role, req);
        return BaseResult.ofSuccess();
    }


    /**
     * 删除角色的配置
     *
     * @param fieldId 字段ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long fieldId) {
        baseMapper.delete(new LambdaQueryWrapper<SysRoleField>()
                .eq(SysRoleField::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(SysRoleField::getFieldId, fieldId));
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


    /**
     * 查询角色的所有字段权限配置
     *
     * @param roleId  角色id
     * @param menuIds 菜单ids
     * @return 字段权限列表
     */
    public List<SysFieldSchemeVo> listFieldsByRoleIdAndMenuIds(Long roleId, Set<Long> menuIds) {
        if (CollUtil.isEmpty(menuIds) || Objects.isNull(roleId)) {
            return Lists.newArrayList();
        }
        return baseMapper.listFieldsByRoleIdAndMenuIds(roleId, menuIds);
    }


}
