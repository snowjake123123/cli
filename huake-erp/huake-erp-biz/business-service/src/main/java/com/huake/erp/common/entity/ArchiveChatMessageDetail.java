package com.huake.erp.common.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 档案关联WhatsApp聊天消息明细表
 * 关联主表archive_main_chat_relation，存储单条聊天消息明细
 */
@Data
@TableName("archive_chat_message_detail")
public class ArchiveChatMessageDetail {
    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 关联主汇总表archive_main_chat_relation.id
     */
    private Long mainRelationId;

    /**
     * 对话id（同主表）
     */
    private String serialized;

    /**
     * WhatsApp账号ID（同主表）
     */
    private Long accountId;

    /**
     * 原始消息ID（关联jh-erp-chat.message.message_id）
     */
    private String messageId;

    /**
     * 消息内容（文本/媒体摘要）
     */
    private String messageBody;

    /**
     * 消息类型（文本、图片、语音等）
     */
    private String messageType;

    /**
     * 是否自己发送：0-否 1-是
     */
    private Integer fromMe;

    /**
     * 消息发送时间（转换message.timestamp为datetime）
     */
    private LocalDateTime sendTime;

    /**
     * 是否包含媒体：0-否 1-是
     */
    private Integer hasMedia;

    /**
     * 租户ID
     */
    private Long tenantId;

    /**
     * 组织ID
     */
    private Long orgId;

    /**
     * 数据同步时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 删除标志：0-未删 1-已删
     */
    private Integer deleteFlag;
}
