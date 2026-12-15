package com.huake.erp.mail.api.dto;

import cn.hutool.extra.mail.MailAccount;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MailSendDto implements Serializable {

    private String from;
    private String[] to;
    private String replayTo;
    private Long sendId;
    private String replyAddress;
    private String subject;
    private String content;
    private MailAccount mailAccount;
    /**
     * 是否启用群发单显模式。
     * 内部免登录发送接口不具备租户、组织和邮箱额度上下文，传 true 将被明确拒绝。
     */
    private Boolean massSendSingleShow;
}
