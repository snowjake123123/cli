package com.huake.erp.common.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("archive_main_chat_relation")
public class ArchiveMainChatRelation {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String serialized;
    private Long accountId;
    private String number;
    private Integer billType;
    private Long billId;
    private Long archiveContactId;
    private String contactName;
    private String accountType;
    private String chatNumber;
    private Long chatContactId;
    private Integer messageCount;
    private String lastMessage;
    private Date lastMessageTime;
    private String phone;
    private Long orgId;
    private Long tenantId;
    private Date createTime;
}
