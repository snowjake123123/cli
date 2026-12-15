package com.huake.erp.system.api.message;

import com.huake.erp.common.mq.message.MqMessage;
import com.huake.erp.system.api.constants.SystemConstants;
import com.huake.erp.system.api.enums.SystemMethodEnum;

/**
 * 系统消息类
 *
 * @author 杨海生
 * @since 2025-7-21
 */
public class SystemMessage extends MqMessage {

    /**
     * 投递带原来源、操作人员和成功时点的邮件业务事实。
     *
     * @return 系统消息
     */
    public static SystemMessage handlerMailFollowupAction() {
        SystemMessage message = new SystemMessage();
        message.setTopic(SystemConstants.SYSTEM_TOPIC);
        message.setTag(SystemConstants.SYSTEM_TGA_CRM_FOLLOWED_UP);
        message.setMethodName(SystemMethodEnum.HANDLER_MAIL_FOLLOWUP_ACTION.name());
        return message;
    }
    /**
     * 创建处理已处理邮件的系统消息
     *
     * @return 系统消息
     */
    public static SystemMessage handlerProcessedMail() {
        SystemMessage message = new SystemMessage();
        message.setTopic(SystemConstants.SYSTEM_TOPIC);
        message.setTag(SystemConstants.SYSTEM_TGA_CRM_FOLLOWED_UP);
        message.setMethodName(SystemMethodEnum.HANDLER_PROCESSED_MAIL.name());
        return message;
    }

    /**
     * 处理接收邮件 将客户对应的当前账号进入到待跟进处理
     */
    public static SystemMessage handlerReceiveMailCrmContactTime() {
        SystemMessage message = new SystemMessage();
        message.setTopic(SystemConstants.SYSTEM_TOPIC);
        message.setTag(SystemConstants.SYSTEM_TGA_CRM_FOLLOWED_UP);
        message.setMethodName(SystemMethodEnum.HANDLER_RECEIVE_MAIL_CRM_CONTACT_TIME.name());
        return message;
    }

    /**
     * 处理接收邮件 将客户对应的当前账号进入到待跟进处理
     */
    public static SystemMessage handlerSendEmailCrmContactTime() {
        SystemMessage message = new SystemMessage();
        message.setTopic(SystemConstants.SYSTEM_TOPIC);
        message.setTag(SystemConstants.SYSTEM_TGA_CRM_FOLLOWED_UP);
        message.setMethodName(SystemMethodEnum.HANDLER_SEND_EMAIL_CRM_CONTACT_TIME.name());
        return message;
    }

}
