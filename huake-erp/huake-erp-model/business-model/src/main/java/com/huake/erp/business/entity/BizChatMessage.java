package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.Date;

/**
 * 聊天记录表(BizChatMessage)实体类
 *
 * @author sunxk
 * @since 2023-03-27
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "biz_chat_message")
@ApiModel(value = "BizChatMessage", description = "聊天记录表")
public class BizChatMessage extends BaseModel {

    @Serial
    private static final long serialVersionUID = 314067107563875403L;


    @ApiModelProperty(value = "消息id", hidden = true)
    @TableId
    private Long messageId;

    @ApiModelProperty("引用的消息ID，即回复哪条消息")
    private Long quotedMessageId;

    @ApiModelProperty("被引用消息的发送者ID")
    private Long quotedUserId;

    @ApiModelProperty("成员id")
    private Long userId;

    @ApiModelProperty("组群Id")
    @NotNull(message = "{NotNull.BizChatMessage.groupId}")
    private Long groupId;

    @ApiModelProperty("聊天内容")
    @NotBlank(message = "{NotBlank.BizChatMessage.content}")
    private String content;

    @ApiModelProperty("聊天附件关联id")
    private Long relatedId;

    @ApiModelProperty("消息类型 0:文字 1:图片 2:文件 3:链接")
    @NotNull(message = "{NotNull.BizChatMessage.messageType}")
    private Integer messageType = 0;

    @ApiModelProperty("提醒谁 @userId 多个逗号分隔")
    private String directMember;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty("消息状态：0正常，1已撤回")
    private Integer messageStatus = 0;

    @ApiModelProperty("撤回时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date recalledAt;

    @ApiModelProperty("撤回人用户ID")
    private Long recalledBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @TableField(exist = false)
    @ApiModelProperty(hidden = true)
    private Long createBy;

    @TableField(exist = false)
    @ApiModelProperty(hidden = true)
    private Long updateBy;

    @TableField(exist = false)
    @ApiModelProperty(hidden = true)
    private Date updateTime;

    @TableField(exist = false)
    @ApiModelProperty("引用消息内容")
    private String quotedContent;

    @TableField(exist = false)
    @ApiModelProperty("引用原消息发送人")
    private Long quotedOriginUserId;

    @TableField(exist = false)
    @ApiModelProperty("引用原消息发送时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date quotedCreateTime;

    @TableField(exist = false)
    @ApiModelProperty("引用的消息类型")
    private Integer quotedMessageType;

    @TableField(exist = false)
    @ApiModelProperty("引用的聊天附件关联id")
    private Long quotedRelatedId;

    @TableField(exist = false)
    @ApiModelProperty("引用消息状态：0正常，1已撤回")
    private Integer quotedMessageStatus;

    @ApiModelProperty("附件信息")
    @TableField(exist = false)
    private BizFileReq fileReq;
}

