package com.huake.erp.system.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import static com.huake.erp.system.api.constants.SystemConstants.SYSTEM_TGA_CRM_FOLLOWED_UP;

/**
 * 系统方法枚举
 * @author 杨海生
 * @since 2025-7-21
 */
@Getter
@AllArgsConstructor
public enum SystemMethodEnum {

    /**
     * 处理已处理邮件方法
     */
    HANDLER_PROCESSED_MAIL("handlerProcessedMail", "处理已处理邮件", SYSTEM_TGA_CRM_FOLLOWED_UP),

    HANDLER_MAIL_FOLLOWUP_ACTION("handlerMailFollowupAction", "登记邮件待跟进成功事实", SYSTEM_TGA_CRM_FOLLOWED_UP),

    /**
     * 处理发送邮件CRM联系时间方法
     */
    HANDLER_SEND_EMAIL_CRM_CONTACT_TIME("handlerSendEmailCrmContactTime", "处理发送邮件CRM联系时间", SYSTEM_TGA_CRM_FOLLOWED_UP),

    /**
     * 处理接收邮件CRM联系时间方法
     */
    HANDLER_RECEIVE_MAIL_CRM_CONTACT_TIME("handlerReceiveMailCrmContactTime", "处理接收邮件CRM联系时间", SYSTEM_TGA_CRM_FOLLOWED_UP),

    /**
     * 处理联系CRM联系时间方法
     */
    HANDLER_CONTACT_CRM_CONTACT_TIME("handlerContactCrmContactTime", "处理联系CRM联系时间", SYSTEM_TGA_CRM_FOLLOWED_UP),

    /**
     * 处理指导建议方法
     */
    HANDLER_GUIDE_SUGGESTION("handlerGuideSuggestion", "处理指导建议", SYSTEM_TGA_CRM_FOLLOWED_UP),

    /**
     * 处理日程方法
     */
    HANDLER_SCHEDULE("handlerSchedule", "处理日程", SYSTEM_TGA_CRM_FOLLOWED_UP);

    /**
     * 方法名称
     */
    private final String methodName;

    /**
     * 方法描述
     */
    private final String description;

    /**
     * 所属标签
     */
    private final String tag;

    /**
     * 根据方法名获取枚举
     * @param methodName 方法名
     * @return 系统方法枚举
     */
    public static SystemMethodEnum getByMethodName(String methodName) {
        return getByEnumName(methodName);
    }

    /**
     * 根据方法名获取枚举
     *
     * @param enumName 枚举名
     * @return 系统方法枚举
     */
    public static SystemMethodEnum getByEnumName(String enumName) {
        for (SystemMethodEnum methodEnum : values()) {
            if (methodEnum.name().equals(enumName)) {
                return methodEnum;
            }
        }
        return null;
    }

    /**
     * 根据标签获取方法列表
     * @param tag 标签名
     * @return 方法枚举数组
     */
    public static SystemMethodEnum[] getByTag(String tag) {
        return java.util.Arrays.stream(values())
                .filter(method -> method.getTag().equals(tag))
                .toArray(SystemMethodEnum[]::new);
    }
}
