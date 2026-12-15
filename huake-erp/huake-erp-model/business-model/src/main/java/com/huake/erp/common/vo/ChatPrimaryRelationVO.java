package com.huake.erp.common.vo;


import lombok.Data;

import java.util.Date;

/**
 * 沟通主关联记录VO
 */
@Data
public class ChatPrimaryRelationVO {
    private Long relationId;
    private Integer archiveType;
    private Long archiveId;
    private String archiveName;       // 档案名称（客户/供货商等）
    private Long contactId;
    private String contactName;       // 联系人姓名
    private String whatsappNumber;
    private Long whatsappAccountId;
    private String accountNo;         // 账号
    private String accountDisplayName; // 账号显示名称
    private Long whatsappContactId;
    private String chatSerialized;
    private Boolean isActive;
    private Integer matchSource;
    private Date matchTime;
    private String matchByName;       // 匹配人姓名
    private Date lastChatTime;
    private Integer chatCount;
    private Integer unreadCount;
    private Boolean isDefaultChat;
    private Integer relationStatus;
    private Date createTime;
    private Date updateTime;
}
