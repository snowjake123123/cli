package com.huake.erp.message.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.message.enums.MessageTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 消息记录(MessageRecord)实体类
 *
 * @author sunxk
 * @since 2023-03-29
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "message_record")
@ApiModel(value = "MessageRecord", description = "消息记录")
public class MessageRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 274892365892411644L;


    @ApiModelProperty("消息记录id")
    @TableId
    private Long recordId;

    @ApiModelProperty("消息id")
    private Long messageId;

    @ApiModelProperty("接收者id")
    private Long userId;

    @ApiModelProperty("是否已读")
    private Boolean isRead;

    @ApiModelProperty("查阅时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date readTime;

    @ApiModelProperty("是否回收")
    private Boolean isRecycle;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty(value = "删除状态")
    private Integer deleteFlag;

    @ApiModelProperty(value = "租户id", hidden = true)
    private Long tenantId;


    @ApiModelProperty("消息类型")
    @TableField(exist = false)
    private String msgTypeStr;

    @ApiModelProperty(value = "消息类型")
    @TableField(exist = false)
    private Integer messageType;

    @ApiModelProperty(value = "消息key")
    @TableField(exist = false)
    private String messageKey;

    @ApiModelProperty(value = "消息标题")
    @TableField(exist = false)
    private String msgTitle;

    @ApiModelProperty(value = "消息内容")
    @TableField(exist = false)
    private String msgContent;

    @ApiModelProperty("消息是否跳转")
    @TableField(exist = false)
    private Boolean isJump;

    @ApiModelProperty("组织id")
    @TableField(exist = false)
    private Long orgId;

    @ApiModelProperty("组织名称")
    @TableField(exist = false)
    private String orgName;

    @ApiModelProperty("消息跳转路径")
    @TableField(exist = false)
    private List<MessageJump> messageJumpList;

    public String getMsgTypeStr() {
        return MessageTypeEnum.parseMsgTypeStr(this.messageType);
    }


}

