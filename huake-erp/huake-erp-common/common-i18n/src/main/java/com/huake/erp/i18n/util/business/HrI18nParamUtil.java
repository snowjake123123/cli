package com.huake.erp.i18n.util.business;

import com.huake.erp.i18n.constant.I18nDateConstant;
import com.huake.erp.i18n.constant.hr.I18nHrConstant;
import com.huake.erp.i18n.constant.hr.I18nHrParamsConstant;
import com.huake.erp.i18n.util.I18nParamBuilder;
import com.huake.erp.model.base.i18n.I18nParam;

import java.util.Date;

/**
 * hr模块公共i18n公共处理类
 *
 * @author heyangyang
 * @since 2025-12-29
 */

public class HrI18nParamUtil {

    /**
     * 方案备考人已存在提示信息调整
     *
     * @param assessee  被考核人信息
     * @param cycleTime 考核周期
     * @return I18nParam 组装信息
     */
    public static I18nParam getSchemeAssessorsPrompt(String assessee, Date cycleTime) {
        return I18nParamBuilder.create()
                .key(I18nHrConstant.HR_SCHEME_ASSESSORS_PROMPT)
                .addStringField(I18nHrParamsConstant.ASSESSOR, assessee)
                .addDateField(I18nHrParamsConstant.CYCLE_TIME, cycleTime, I18nDateConstant.DATE_FORMAT_YYYYMM_FULL)
                .build();
    }

}
