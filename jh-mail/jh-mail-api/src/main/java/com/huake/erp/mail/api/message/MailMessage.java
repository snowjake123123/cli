package com.huake.erp.mail.api.message;

import com.huake.erp.common.mq.message.MqMessage;
import com.huake.erp.mail.api.enums.MailMethodEnum;

import java.io.Serial;

import static com.huake.erp.mail.api.constants.MailGroupTagConstants.MAIL_TGA_MAIL_ACCOUNT_INFO;
import static com.huake.erp.mail.api.constants.MailGroupTagConstants.MAIL_TGA_MAIL_MERGER;
import static com.huake.erp.mail.api.constants.MailGroupTagConstants.MAIL_TGA_MAIL_RECIPIENT_SUGGEST;
import static com.huake.erp.mail.api.constants.MailGroupTagConstants.MAIL_TGA_MAIL_RECEIVE_DISPENSE;
import static com.huake.erp.mail.api.constants.MailGroupTagConstants.MAIL_TGA_MAIL_SEND;
import static com.huake.erp.mail.api.constants.MailGroupTagConstants.MAIL_TOPIC;

/**
 * 邮件消息类
 *
 * @author 杨海生
 * @since 2025-7-22
 */

public final class MailMessage extends MqMessage {

    @Serial
    private static final long serialVersionUID = 2598665483077249777L;


    public static MailMessage saveBatch() {
        MailMessage message = new MailMessage();
        message.setTopic(MAIL_TOPIC);
        message.setTag(MAIL_TGA_MAIL_MERGER);
        message.setMethodName(MailMethodEnum.SAVE_BATCH.name());
        return message;
    }

    public static MailMessage deleteClueMailsByEmailsAndUserIds() {
        MailMessage message = new MailMessage();
        message.setTopic(MAIL_TOPIC);
        message.setTag(MAIL_TGA_MAIL_RECEIVE_DISPENSE);
        message.setMethodName(MailMethodEnum.DELETE_CLUE_MAILS_BY_EMAILS_AND_USER_IDS.name());
        return message;
    }

    public static MailMessage initUserVirtualMailAccount() {
        MailMessage message = new MailMessage();
        message.setTopic(MAIL_TOPIC);
        message.setTag(MAIL_TGA_MAIL_ACCOUNT_INFO);
        message.setMethodName(MailMethodEnum.INIT_USER_VIRTUAL_MAIL_ACCOUNT.name());
        return message;
    }

    public static MailMessage closeJunkSwitch() {
        MailMessage message = new MailMessage();
        message.setTopic(MAIL_TOPIC);
        message.setTag(MAIL_TGA_MAIL_ACCOUNT_INFO);
        message.setMethodName(MailMethodEnum.CLOSE_JUNK_SWITCH.name());
        return message;
    }

    /**
     * 群发单显异步发送消息
     *
     * @return 群发单显异步发送消息
     */
    public static MailMessage sendMassSingleShow() {
        MailMessage message = new MailMessage();
        message.setTopic(MAIL_TOPIC);
        message.setTag(MAIL_TGA_MAIL_SEND);
        message.setMethodName(MailMethodEnum.SEND_MASS_SINGLE_SHOW.name());
        return message;
    }

    /**
     * 批量更新收件人联想消息
     *
     * @return 收件人联想消息
     */
    public static MailMessage upsertRecipientSuggestBatch() {
        MailMessage message = new MailMessage();
        message.setTopic(MAIL_TOPIC);
        message.setTag(MAIL_TGA_MAIL_RECIPIENT_SUGGEST);
        message.setMethodName(MailMethodEnum.UPSERT_RECIPIENT_SUGGEST_BATCH.name());
        return message;
    }


}
