package com.huake.erp.business.util;

import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SupportCurrencyEnum;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysParamSettingService;

import java.util.Objects;

/**
 * 组织本位币上下文（GGXM-2285）。
 * 换算链路统一读取当前租户、组织的本位币，复用参数系统缓存及合法默认值。
 * 上下文缺失或参数读取失败时阻断换算，后台任务须先绑定业务身份。
 *
 * @author 杨海生
 * @since 2026-10-13
 */
public final class OrgBaseCurrencyContext {

    private OrgBaseCurrencyContext() {
    }

    /**
     * 获取当前组织的本位币英文简称，无法确认配置时阻断换算。
     *
     * @return 参数系统返回的合法本位币英文简称，含合法默认 CNY
     * @throws ServiceException 租户或组织缺失、配置不可用或查询异常
     */
    public static String currentBaseCurrency() {
        try {
            // 1. 使用同一份业务身份，避免轻量上下文取组织、完整上下文取租户
            SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
            if (Objects.isNull(simpleUser) || !JHLongUtil.isNotNullOrZero(simpleUser.getTenantId())
                    || !JHLongUtil.isNotNullOrZero(simpleUser.getOrgId())) {
                throw new ServiceException(CommonErrorCode.MISSING_SYS_CONFIG);
            }
            // 2. 仅接受参数系统成功返回的合法币别，不把异常或空结果当成默认 CNY
            SysParamSettingService paramSettingService = SpringUtil.getBean(SysParamSettingService.class);
            SysParamSetting setting = paramSettingService.getParamValueByKeyAndOrg(
                    SysParamKeyEnum.ORG_BASE_CURRENCY.getParamKey(), simpleUser.getOrgId(), simpleUser.getTenantId());
            if (Objects.isNull(setting) || !SupportCurrencyEnum.checkValueWithEn(setting.getParamValue())) {
                throw new ServiceException(CommonErrorCode.MISSING_SYS_CONFIG);
            }
            return setting.getParamValue();
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException(CommonErrorCode.MISSING_SYS_CONFIG, e);
        }
    }
}
