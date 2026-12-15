package com.huake.erp.workflow.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.entity.PcsFlowParamSetting;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.workflow.dao.PcsFlowParamSettingMapper;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.Objects;

/**
 * 针对表【pcs_flow_param_setting(流程参数配置表)】的Service实现
 *
 * @author wangkai
 * @since 2023-02-24
 */
@Service
public class PcsFlowParamSettingService extends ServiceImpl<PcsFlowParamSettingMapper, PcsFlowParamSetting> {

    public PcsFlowParamSetting get() {
        SecurityUserInfo user = SecurityUtil.getUser();
        return getByOrgId(user.getOrgId(), user.getTenantId());

    }

    public PcsFlowParamSetting getByOrgId(Long orgId, Long tenantId) {
        PcsFlowParamSetting paramSetting = baseMapper.getByOrgId(SecurityUtil.getUser().getOrgId());
        if (Objects.isNull(paramSetting)) {
            paramSetting = new PcsFlowParamSetting();
            paramSetting.setOrgId(orgId);
            paramSetting.setTenantId(tenantId);
            paramSetting.setId(null);
            paramSetting.setIsForwardAfterOver(Boolean.FALSE);
            paramSetting.setIsAgreeSameAutoPasses(Boolean.FALSE);
        }
        return paramSetting;
    }

    public BaseResult<Object> set(PcsFlowParamSetting paramSetting) {
        SecurityUserInfo user = SecurityUtil.getUser();
        PcsFlowParamSetting setting = baseMapper.getByOrgId(SecurityUtil.getUser().getOrgId());
        if (Objects.isNull(setting)) {
            setting = new PcsFlowParamSetting();
            setting.setCreateBy(user.getCreateBy());
            setting.setCreateTime(new Date());
            setting.setOrgId(user.getOrgId());
            setting.setTenantId(user.getTenantId());
            setting.setId(null);
        }
        setting.setIsForwardAfterOver(paramSetting.getIsForwardAfterOver());
        setting.setIsAgreeSameAutoPasses(paramSetting.getIsAgreeSameAutoPasses());
        setting.setFlowAdmin(paramSetting.getFlowAdmin());
        setting.setUpdateBy(user.getCreateBy());
        setting.setUpdateTime(new Date());
        return BaseResult.ofSuccess(saveOrUpdate(setting));
    }
}

