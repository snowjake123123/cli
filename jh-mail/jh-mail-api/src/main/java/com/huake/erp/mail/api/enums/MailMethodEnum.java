package com.huake.erp.mail.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import static com.huake.erp.mail.api.constants.MailGroupTagConstants.MAIL_TAG_MAIL_SYNC_NEW;
import static com.huake.erp.mail.api.constants.MailGroupTagConstants.MAIL_TGA_MAIL_ACCOUNT_INFO;
import static com.huake.erp.mail.api.constants.MailGroupTagConstants.MAIL_TGA_MAIL_MERGER;
import static com.huake.erp.mail.api.constants.MailGroupTagConstants.MAIL_TGA_MAIL_RECIPIENT_SUGGEST;
import static com.huake.erp.mail.api.constants.MailGroupTagConstants.MAIL_TGA_MAIL_RECEIVE_DISPENSE;
import static com.huake.erp.mail.api.constants.MailGroupTagConstants.MAIL_TGA_MAIL_SEND;

@Getter
@AllArgsConstructor
public enum MailMethodEnum {

    SYNC_NEW_MAIL("receiveNewMails", "同步新邮件", MAIL_TAG_MAIL_SYNC_NEW),
    SAVE_BATCH("saveBatch", "批量保存邮件合并记录", MAIL_TGA_MAIL_MERGER),
    DELETE_CLUE_MAILS_BY_EMAILS_AND_USER_IDS("deleteClueMailsByEmailsAndUserIds", "根据邮件地址和分管人删除线索邮件", MAIL_TGA_MAIL_RECEIVE_DISPENSE),
    INIT_USER_VIRTUAL_MAIL_ACCOUNT("initUserVirtualMailAccount", "初始化用户虚拟邮箱账号", MAIL_TGA_MAIL_ACCOUNT_INFO),
    CLOSE_JUNK_SWITCH("closeJunkSwitch", "关闭组织的垃圾邮件开关", MAIL_TGA_MAIL_ACCOUNT_INFO),
    SEND_MASS_SINGLE_SHOW("sendMassSingleShow", "群发单显异步发送", MAIL_TGA_MAIL_SEND),
    UPSERT_RECIPIENT_SUGGEST_BATCH("upsertRecipientSuggestBatch", "批量更新收件人联想", MAIL_TGA_MAIL_RECIPIENT_SUGGEST);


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
     *
     * @param methodName 方法名
     * @return 系统方法枚举
     */
    public static MailMethodEnum getByMethodName(String methodName) {
        return getByEnumName(methodName);
    }


    /**
     * 根据方法名获取枚举
     *
     * @param enumName 枚举名
     * @return 系统方法枚举
     */
    public static MailMethodEnum getByEnumName(String enumName) {
        for (MailMethodEnum methodEnum : values()) {
            if (methodEnum.name().equals(enumName)) {
                return methodEnum;
            }
        }
        return null;
    }

    /**
     * 根据标签获取方法列表
     *
     * @param tag 标签名
     * @return 方法枚举数组
     */
    public static MailMethodEnum[] getByTag(String tag) {
        return java.util.Arrays.stream(values())
                .filter(method -> method.getTag().equals(tag))
                .toArray(MailMethodEnum[]::new);
    }
}
