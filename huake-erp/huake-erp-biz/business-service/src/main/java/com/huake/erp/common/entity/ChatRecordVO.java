package com.huake.erp.common.entity;

import lombok.Data;

import java.util.Date;

@Data
public class ChatRecordVO {
    // 消息基本信息
    private Long id;
    private String messageId;
    private String body;              // 消息内容
    private String type;              // 消息类型
    private Boolean fromMe;           // 是否自己发送
    private String author;            // 发送者
    private Date messageTime;         // 消息时间
    private String formattedTime;     // 格式化时间（如：11-17 10:32）

    // 关联的档案信息
    private Long contactId;           // 联系人ID
    private String contactName;       // 联系人姓名
    private String contactPosition;   // 联系人职务

    // 客户信息
    private Long customerId;          // 客户ID
    private String customerName;      // 客户名称
    private String customerCode;      // 客户编码

    // WhatsApp账号信息
    private String whatsappNumber;    // WhatsApp号码
    private String accountNo;         // 账号
    private String accountType;       // 账号类型
    private String accountDisplayName; // 账号显示名称

    // 对话信息
    private String conversationName;  // 对话名称
    private String pushName;          // WhatsApp显示名称

    // 消息状态
    private Integer ack;              // 消息状态
    private Boolean hasMedia;         // 是否包含媒体
    private Boolean isForwarded;      // 是否转发

    // 关联关系信息
    private Long relationId;          // 关联ID
    private Date lastChatTime;        // 最后沟通时间
    private Integer chatCount;        // 沟通次数
    private Integer unreadCount;      // 未读消息数
}
