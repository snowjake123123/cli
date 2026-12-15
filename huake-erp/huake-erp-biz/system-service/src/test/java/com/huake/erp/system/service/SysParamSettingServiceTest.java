package com.huake.erp.system.service;

import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysParamValueTypeEnum;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 群发单显系统参数服务端校验测试。
 */
class SysParamSettingServiceTest {

    private final SysParamSettingService service = new SysParamSettingService();

    @Test
    void minimumIntervalBoundariesAndClientTypeOverride() {
        assertValidInterval(
                SysParamKeyEnum.MAIL_MASS_SINGLE_SHOW_MIN_INTERVAL_SECONDS.getParamKey(),
                "30", SysParamValueTypeEnum.STRING.getType());
        assertValidInterval(
                SysParamKeyEnum.MAIL_MASS_SINGLE_SHOW_MIN_INTERVAL_SECONDS.getParamKey(),
                "300", null);

        assertInvalidInterval(SysParamKeyEnum.MAIL_MASS_SINGLE_SHOW_MIN_INTERVAL_SECONDS.getParamKey(), "29");
        assertInvalidInterval(SysParamKeyEnum.MAIL_MASS_SINGLE_SHOW_MIN_INTERVAL_SECONDS.getParamKey(), "301");
    }

    @Test
    void maximumIntervalBoundariesAndInvalidFormats() {
        assertValidInterval(
                SysParamKeyEnum.MAIL_MASS_SINGLE_SHOW_MAX_INTERVAL_SECONDS.getParamKey(),
                "360", SysParamValueTypeEnum.CHECKBOX.getType());
        assertValidInterval(
                SysParamKeyEnum.MAIL_MASS_SINGLE_SHOW_MAX_INTERVAL_SECONDS.getParamKey(),
                "900", SysParamValueTypeEnum.FLOAT.getType());

        assertInvalidInterval(SysParamKeyEnum.MAIL_MASS_SINGLE_SHOW_MAX_INTERVAL_SECONDS.getParamKey(), "359");
        assertInvalidInterval(SysParamKeyEnum.MAIL_MASS_SINGLE_SHOW_MAX_INTERVAL_SECONDS.getParamKey(), "901");
        assertInvalidInterval(SysParamKeyEnum.MAIL_MASS_SINGLE_SHOW_MAX_INTERVAL_SECONDS.getParamKey(), "360.0");
        assertInvalidInterval(SysParamKeyEnum.MAIL_MASS_SINGLE_SHOW_MAX_INTERVAL_SECONDS.getParamKey(), "not-a-number");
        assertInvalidInterval(SysParamKeyEnum.MAIL_MASS_SINGLE_SHOW_MAX_INTERVAL_SECONDS.getParamKey(), "2147483648");
    }

    @Test
    void unrelatedParameterKeepsItsOriginalValueAndType() {
        SysParamSetting setting = buildSetting("MAIL_READ_TRACE", "true",
                SysParamValueTypeEnum.CHECKBOX.getType());

        assertTrue(service.validateAndNormalizeMailMassSingleShowIntervalParam(setting));
        assertEquals("true", setting.getParamValue());
        assertEquals(SysParamValueTypeEnum.CHECKBOX.getType(), setting.getParamValueType());
    }

    private void assertValidInterval(String paramKey, String paramValue, Integer clientValueType) {
        SysParamSetting setting = buildSetting(paramKey, paramValue, clientValueType);

        assertTrue(service.validateAndNormalizeMailMassSingleShowIntervalParam(setting));
        assertEquals(SysParamValueTypeEnum.NUMBER.getType(), setting.getParamValueType());
        assertEquals(String.valueOf(Integer.parseInt(paramValue)), setting.getParamValue());
    }

    private void assertInvalidInterval(String paramKey, String paramValue) {
        SysParamSetting setting = buildSetting(paramKey, paramValue, SysParamValueTypeEnum.STRING.getType());

        assertFalse(service.validateAndNormalizeMailMassSingleShowIntervalParam(setting));
    }

    private SysParamSetting buildSetting(String paramKey, String paramValue, Integer paramValueType) {
        SysParamSetting setting = new SysParamSetting();
        setting.setParamKey(paramKey);
        setting.setParamValue(paramValue);
        setting.setParamValueType(paramValueType);
        return setting;
    }
}
