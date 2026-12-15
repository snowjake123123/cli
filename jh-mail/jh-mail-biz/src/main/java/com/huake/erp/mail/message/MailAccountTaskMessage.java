package com.huake.erp.mail.message;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 邮件账号同步任务消息
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class MailAccountTaskMessage implements Serializable {

    /**
     * 账户id
     */
    private long accountId;

    /**
     * 邮箱创建时间
     */
    private Date createTime;

    /**
     * 收件人邮箱账号
     */
    private String receiveAccount;

    /**
     * 用户id
     */
    private long userId;

    /**
     * 组织id
     */
    private long orgId;

    /**
     * 租户id
     */
    private long tenantId;
    /**
     * 账户下要同步的文件夹列表
     */
    private List<MailFolderMessage> mailFolderMessages;

}
