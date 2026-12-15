package com.huake.erp.common.entity;

import lombok.Data;

import java.util.Date;

@Data
public class ChatPrimaryRelation {
    private Long relationId;
    private Integer archiveType;      // 档案类型：58 客户档案 59 供货商 60 承运商 61 服务商
    private Long archiveId;           // 档案主键ID
    private Long contactId;           // 联系人ID
    private String whatsappNumber;    // WhatsApp号码
    private Long whatsappContactId;   // WhatsApp联系人ID
    private Long whatsappAccountId;   // WhatsApp账号ID
    private String chatSerialized;    // 对话序列号
    private Boolean isActive;         // 是否有效
    private Integer matchSource;      // 匹配来源
    private Date matchTime;           // 匹配时间
    private Long matchBy;             // 匹配人
    private Date lastChatTime;        // 最后沟通时间
    private Integer chatCount;        // 沟通次数
    private Integer unreadCount;      // 未读消息数
    private Boolean isDefaultChat;    // 是否默认沟通渠道
    private Integer relationStatus;   // 关联状态
    private Long orgId;               // 组织ID
    private Long tenantId;            // 租户ID
    private Date createTime;          // 创建时间
    private Date updateTime;          // 更新时间
}
