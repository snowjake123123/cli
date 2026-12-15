package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.HrParamSettingMapper;
import com.huake.erp.hr.entity.HrParamOrgSetting;
import com.huake.erp.hr.vo.req.HrParamOrgSettingUpdateVo;
import com.huake.erp.hr.vo.resp.HrParamSettingRespVo;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysParamValueTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * @author jiangzc
 * @since 2026-04-14
 */
@Service
public class HrEmployeeParamSettingService extends ServiceImpl<HrParamSettingMapper, HrParamOrgSetting> {
    public List<HrParamSettingRespVo> getSettingsRespVoByModuleIds(List<Integer> moduleIds) {
        return baseMapper.getSettingsRespVoByModuleId(moduleIds, SecurityUtil.getUser().getOrgId());
    }

    public BaseResult<Boolean> setValue(HrParamOrgSettingUpdateVo updateVo) {
        List<HrParamOrgSettingUpdateVo.SettingItem> settingList = updateVo.getSettingList();
        if (CollUtil.isEmpty(settingList)) {
            return BaseResult.ofSuccess();
        }
        for (HrParamOrgSettingUpdateVo.SettingItem settingItem : settingList) {
            if (!settingItem.getParamValueType().equals(SysParamValueTypeEnum.CHECKBOX.getType()) && CharSequenceUtil.isEmpty(settingItem.getParamValue())) {
                return BaseResult.ofFail(AdminErrorCode.PARAMETER_VALUE_CANNOT_BE_EMPTY);
            }
            if (Boolean.FALSE.equals(checkParamValid(settingItem))) {
                return BaseResult.ofFail(AdminErrorCode.PARAMETER_FORMAT_ERROR);
            }
            if (Objects.equals(settingItem.getParamValueType(), SysParamValueTypeEnum.FLOAT.getType())
                    || Objects.equals(settingItem.getParamValueType(), SysParamValueTypeEnum.PERCENTAGE.getType())) {
                BigDecimal bigDecimal = new BigDecimal(settingItem.getParamValue());
                settingItem.setParamValue(bigDecimal.stripTrailingZeros().toPlainString());
            }

            SecurityUserInfo user = SecurityUtil.getUser();
            HrParamOrgSetting hrParamOrgSetting = baseMapper.selectOne(new LambdaQueryWrapper<>(HrParamOrgSetting.class)
                    .eq(HrParamOrgSetting::getParamKey, settingItem.getParamKey())
                    .eq(HrParamOrgSetting::getOrgId, user.getOrgId())
                    .eq(HrParamOrgSetting::getTenantId, user.getTenantId()));
            if (ObjectUtil.isNull(hrParamOrgSetting)) {
                // 新增
                hrParamOrgSetting = new HrParamOrgSetting();
                hrParamOrgSetting.setParamKey(settingItem.getParamKey());
                hrParamOrgSetting.setParamValue(settingItem.getParamValue());
                hrParamOrgSetting.setOrgId(user.getOrgId());
                hrParamOrgSetting.setTenantId(user.getTenantId());
                baseMapper.insert(hrParamOrgSetting);
            } else {
                // 修改
                hrParamOrgSetting.setParamValue(settingItem.getParamValue());
                baseMapper.updateById(hrParamOrgSetting);
            }
        }
        return BaseResult.ofSuccess();
    }

    private boolean checkParamValid(HrParamOrgSettingUpdateVo.SettingItem paramSetting) {
        SysParamValueTypeEnum typeEnum = SysParamValueTypeEnum.getEnumByType(paramSetting.getParamValueType());
        String paramValue = paramSetting.getParamValue();
        if (ObjectUtil.isNotNull(typeEnum)) {
            return switch (typeEnum) {
                // 布尔型
                case BOOLEAN, BOOLEAN_SWITCH -> CollUtil.newArrayList("true", "false").contains(paramValue);
                // 字符串
                case STRING -> true;
                // 整数形
                case NUMBER, DROPLIST -> NumberUtil.isInteger(paramValue);
                // 浮点型
                case FLOAT -> NumberUtil.isNumber(paramValue);
                //百分比
                case PERCENTAGE -> NumberUtil.isNumber(paramValue);
                // 时分型
                case HOUR_MIN -> paramValue.matches("(0\\d{1}|1\\d{1}|2[0-3]):([0-5]\\d{1})");
                // 小数型
                case BIGDECIMAL -> NumberUtil.isNumber(paramValue);
                // 单选型
                case RADIO -> true;
                // 多选型
                case CHECKBOX -> true;
            };
        } else {
            return false;
        }
    }
}
