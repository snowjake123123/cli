package com.huake.erp.common.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

/**
 * 主关联沟通记录列表返回VO
 */
@Data
public class ArchiveMainChatListVo {
    private Long id;
    // 最后消息时间
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date lastMessageTime;
    // 沟通联系人
    private String contactName;
    // 档案联系人ID
    private Long contactId;
    // 消息数量
    private Integer messageCount;
    // 最后一条消息
    private String lastMessage;
    // 账号类型
    private String accountType;
    // 沟通联系人的WhatsApp账号
    private String chatNumber;
    // 联系电话
    private String phone;
    // WhatsApp账号ID
    private String accountId;
    // 对话id
    private String serialized;
    // 分管人账号
    private String number;
    // 分管人账号名称
    private String displayName;
    // 分管人名称
    private String chargeUserNames;
}
