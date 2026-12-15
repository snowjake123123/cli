package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 聊天消息接收人及阅读记录。
 */
@Getter
@Setter
@TableName("biz_chat_message_receipt")
@ApiModel(value = "BizChatMessageReceipt", description = "聊天消息接收人及阅读记录")
public class BizChatMessageReceipt extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    private Long orgId;

    private Long groupId;

    private Long messageId;

    private Long userId;

    @ApiModelProperty("是否已读：0未读，1已读")
    private Boolean isRead;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("首次阅读时间")
    private Date readTime;
}
