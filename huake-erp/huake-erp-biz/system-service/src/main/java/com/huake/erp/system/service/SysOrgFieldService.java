package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.system.entity.SysOrgField;
import com.huake.erp.model.system.vo.req.SysOrgFieldUpdateVo;
import com.huake.erp.model.system.vo.resp.SysFieldModuleVo;
import com.huake.erp.model.system.vo.resp.SysFieldVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysOrgFieldMapper;
import com.huake.erp.user.service.SysRoleEditFieldService;
import com.huake.erp.user.service.SysRoleFieldService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * @author wangkai
 * @since 2023-07-26
 */
@Service("sysOrgFieldService")
public class SysOrgFieldService extends ServiceImpl<SysOrgFieldMapper, SysOrgField> {
    @Resource
    private SysRoleFieldService sysRoleFieldService;
    @Resource
    private SysUserConfigColumnService sysUserConfigColumnService;
    @Resource
    private SysOrgSchemeFieldService sysOrgSchemeFieldService;
    @Resource
    private SysRoleEditFieldService sysRoleEditFieldService;

    /**
     * 查询字段
     *
     * @param billId 单据ID
     * @return list
     */
    public List<SysFieldModuleVo> list(Long billId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysFieldModuleVo> moduleList = baseMapper.list(billId,
                user.getOrgId(),
                user.getTenantId());
        Locale locale = UserLocaleContextHolder.getLocale();
        if (!locale.getLanguage().equals("zh")) {
            moduleList.forEach(m -> {
                m.setMdlName(m.getMdlCode());
                m.getFieldList().forEach(f -> {
                    f.setFieldName(f.getFieldCode());
                });
            });
        }
        // 初始化组织字段
        List<SysFieldVo> fieldList = moduleList.stream()
                .flatMap(m -> m.getFieldList().stream()).filter(f -> !f.getIsExists()).toList();
        List<SysOrgField> saveList = BeanUtil.copyToList(fieldList, SysOrgField.class);
        saveList.forEach(f -> {
            f.setOrgId(user.getOrgId());
            f.setCreateBy(user.getUserId());
            f.setCreateName(user.getRealName());
            f.setCreateTime(new Date());
            f.setUpdateBy(user.getUserId());
            f.setUpdateName(user.getRealName());
            f.setUpdateTime(new Date());
        });
        saveBatch(saveList);
        return moduleList;
    }

    /**
     * 更新启用、必录
     *
     * @param req 参数
     * @return 受影响的行
     */
    @Transactional(rollbackFor = Exception.class)
    public int updateStatus(SysOrgFieldUpdateVo req) {
        if (Boolean.FALSE.equals(req.getIsEnable())) {
            // 禁用字段时，删除字段在全局方案、角色、用户的配置
            sysOrgSchemeFieldService.delete(req.getFieldId());
            sysRoleFieldService.delete(req.getFieldId());
            sysRoleEditFieldService.delete(req.getFieldId());
            sysUserConfigColumnService.delete(req.getFieldId());
        }
        return baseMapper.update(new LambdaUpdateWrapper<SysOrgField>()
                .eq(SysOrgField::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(SysOrgField::getFieldId, req.getFieldId())
                .set(SysOrgField::getIsEnable, req.getIsEnable())
                .set(SysOrgField::getIsRequired, req.getIsRequired()));
    }

}
