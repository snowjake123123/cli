package com.huake.erp.mail.event;

import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.Getter;

import java.util.List;

/**
 * 新邮件通知事件
 *
 * @author 杨海生
 * @since 2026-08-06
 */
@Getter
public class MailNewMessageNotificationEvent {

    private final SecurityUserInfo user;

    private final List<MailInfo> mailInfos;

    public MailNewMessageNotificationEvent(SecurityUserInfo user, List<MailInfo> mailInfos) {
        this.user = user;
        this.mailInfos = List.copyOf(mailInfos);
    }
}
