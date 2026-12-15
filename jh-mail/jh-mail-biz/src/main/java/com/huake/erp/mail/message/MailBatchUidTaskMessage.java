package com.huake.erp.mail.message;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 邮件uid批量任务消息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MailBatchUidTaskMessage implements Serializable {

    /**
     * 账户id
     */
    private long accountId;

    /**
     * 收件人邮箱账号
     */
    private String receiveAccount;

    /**
     * 文件夹范围列表,每一个消费中的文件夹由同一个连接负责处理
     */
    private List<FolderRangeMessage> folderRanges = new ArrayList<>();

    /**
     * 创建时间
     */
    private Date createTime;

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
}
