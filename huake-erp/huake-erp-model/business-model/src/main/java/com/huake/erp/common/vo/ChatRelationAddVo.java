package com.huake.erp.common.vo;

import lombok.Data;

/**
 * 聊天关联关系添加VO
 */
@Data
public class ChatRelationAddVo {
    private Integer archiveType;      // 档案类型
    private Long archiveId;           // 档案ID
    private Long contactId;           // 联系人ID
    private String whatsappNumber;    // WhatsApp号码
    private Long whatsappAccountId;   // WhatsApp账号ID
    private Long whatsappContactId;   // WhatsApp联系人ID
    private String chatSerialized;    // 对话序列号
    private String remarks;           // 备注
}

