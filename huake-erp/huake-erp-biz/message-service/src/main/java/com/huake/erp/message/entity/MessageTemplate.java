package com.huake.erp.message.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 消息模板表(MessageTemplate)实体类
 *
 * @author sunxk
 * @since 2023-07-21
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "message_template")
@ApiModel(value = "MessageTemplate", description = "消息模板表")
public class MessageTemplate implements Serializable {


    @Serial
    private static final long serialVersionUID = -2713774249795053416L;

    @TableId
    @ApiModelProperty("消息模板id")
    @NotNull(message = "{NotNull.MessageTemplate.templateId}", groups = {UpdateGroup.class})
    private Long templateId;

    /**
     * @see com.huake.erp.message.enums.MessageTypeEnum
     */
    @ApiModelProperty("模板消息类型")
    @NotNull(message = "{NotNull.MessageTemplate.messageType}")
    private Integer messageType;

    /**
     * @see MessageKeyEnum
     */
    @ApiModelProperty("模板消息key")
    @NotEmpty(message = "{NotEmpty.MessageTemplate.messageKey}")
    private String messageKey;

    @ApiModelProperty("消息模板标题")
    @NotEmpty(message = "{NotEmpty.MessageTemplate.messageTitle}")
    private String messageTitle;

    @ApiModelProperty("消息模板内容")
    @NotEmpty(message = "{NotEmpty.MessageTemplate.messageContent}")
    private String messageContent;

    @ApiModelProperty("消息是否跳转")
    private Boolean isJump;

    @ApiModelProperty("单据类型")
    private Integer billType;

    @ApiModelProperty("单据类型")
    @TableField(exist = false)
    private String billTypeDesc;

    @ApiModelProperty("删除标志 0未刪除 1已刪除")
    private Integer deleteFlag;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建人名称")
    private String createName;

}

