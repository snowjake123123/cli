package com.huake.erp.i18n.util.business;

import com.huake.erp.i18n.constant.I18nDateConstant;
import com.huake.erp.i18n.constant.sys.I18nSysConstant;
import com.huake.erp.i18n.constant.sys.I18nSysParamsConstant;
import com.huake.erp.model.base.i18n.I18nParam;
import com.huake.erp.i18n.util.I18nParamBuilder;

import java.util.Date;

/**
 * 系统构造国际化数据
 *
 * @author heyangyang
 * @since 2025-11-18
 */

public class SysI18nParamUtil {

    /**
     * 参会日程消息
     *
     * @param code      编码
     * @param theme     主题
     * @param minute    分钟
     * @param placeName 地点名称
     * @return I18nParam
     */
    public static I18nParam getScheduleMeetingInfo(String code, String theme, Integer minute, String placeName) {
        return I18nParamBuilder.create()
                .key(I18nSysConstant.SYS_SCHEDULE_INFO_CONTENT)
                .addStringField(I18nSysParamsConstant.CODE, code)
                .addStringField(I18nSysParamsConstant.THEME, theme)
                .addIntegerField(I18nSysParamsConstant.MINUTE, minute)
                .addStringField(I18nSysParamsConstant.PLACE_NAME, placeName)
                .build();
    }

    /**
     * 客户跟进日程消息
     *
     * @param code      编码
     * @param targetShow 显示内容
     * @return I18nParam
     */
    public static I18nParam getScheduleCrmInfo(String code, String targetShow) {
        return I18nParamBuilder.create()
                .key(I18nSysConstant.SYS_SCHEDULE_INFO_CUSTOMER_CONTENT)
                .addStringField(I18nSysParamsConstant.CODE, code)
                .addStringField(I18nSysParamsConstant.TARGET_SHOW, targetShow)
                .build();
    }

    /**
     * 活动日程消息
     *
     * @param executeTime 执行时间
     * @param scheduleContent 活动内容
     * @return I18nParam
     */
    public static I18nParam getScheduleActivityInfo(Date executeTime, String scheduleContent) {
        return I18nParamBuilder.create()
                .key(I18nSysConstant.SYS_SCHEDULE_INFO_ACTIVITY_CONTENT)
                .addDateField(I18nSysParamsConstant.EXECUTE_TIME, executeTime, I18nDateConstant.DATE_FORMAT_YYYYMMDDHHMM_SHORT)
                .addStringField(I18nSysParamsConstant.SCHEDULE_CONTENT, scheduleContent)
                .build();
    }

    /**
     * 修改
     */
    public static I18nParam getChangeUserPwd(Date executeTime, String client) {
        return I18nParamBuilder.create()
                .key(I18nSysConstant.SYS_USER_CHANGE_PASSWORD_CONTENT)
                .addDateField(I18nSysParamsConstant.EXECUTE_TIME, executeTime, I18nDateConstant.DATE_FORMAT_HHMMSS_FULL)
                .addStringField(I18nSysParamsConstant.CLIENT, client)
                .build();
    }
}
