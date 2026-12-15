package com.huake.erp.i18n.util.business;

import com.huake.erp.i18n.constant.I18nCommonConstant;
import com.huake.erp.i18n.constant.I18nCommonParamConstant;
import com.huake.erp.i18n.constant.crm.I18nCrmConstant;
import com.huake.erp.i18n.constant.crm.I18nCrmParamsConstant;
import com.huake.erp.i18n.util.I18nParamBuilder;
import com.huake.erp.model.base.i18n.I18nParam;

import java.util.Date;

/**
 * 客户组装数据
 *
 * @author heyangyang
 * @date 2025/09/30
 */

public class CrmI18nParamUtil {

    /**
     * 指导建议国际化参数调整
     *
     * @param realName 指导人姓名
     * @return I18nParam
     */
    public static I18nParam getGuidingSuggestion(String realName) {
        return I18nParamBuilder.create()
                .key(I18nCrmConstant.CRM_SUPERIOR_GUIDANCE)
                .addStringField(I18nCrmParamsConstant.CRM_SUPERIOR_SUPERVISOR, realName)
                .build();
    }

    /**
     * 客户待跟进原因数据组装
     *
     * @param i18nKey  未成交客户,{day}天无跟进
     * @param dayField 日期数据
     * @param value    值信息
     * @return 国际化数据
     */
    public static I18nParam getFollowedUp(String i18nKey, String dayField, Integer value) {
        return I18nParamBuilder.create()
                .key(i18nKey)
                .addIntegerField(dayField, value)
                .build();
    }

    /**
     * 客户即将释放公海国际化处理
     *
     * @param releaseDate 待释放时间
     * @return 待发布国际化参数
     */
    public static I18nParam getI18nAboutToBeReleased(Date releaseDate) {
        return I18nParamBuilder.create()
                .key(I18nCommonConstant.COMMON_DIRECT_TRANSLATION)
                .addDateField(I18nCommonParamConstant.COMMON_DIRECT_TRANSLATION, releaseDate)
                .build();
    }

    /**
     * 职位即将释放国际化处理
     *
     * @param releaseMsg 职位名称
     * @return 待发布国际化参数
     */
    public static I18nParam getCrmJobRelease(String releaseMsg) {
        return I18nParamBuilder.create()
                .key(I18nCrmConstant.CRM_PRIVATE_SEA_STORAGE_CAPACITY_EXCEEDED)
                .addStringField(I18nCrmParamsConstant.CRM_RELEASE_STATUS_DESCRIPTION, releaseMsg)
                .build();
    }

}
