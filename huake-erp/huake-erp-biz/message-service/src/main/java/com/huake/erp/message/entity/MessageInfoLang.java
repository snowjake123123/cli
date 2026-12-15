package com.huake.erp.message.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 消息内容多语言表
 *
 * @author heyangyang
 * @since 2025-09-22
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("message_info_lang")
@ApiModel(value = "MessageInfoLang对象", description = "消息内容多语言表")
public class MessageInfoLang implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 多语言消息id
    */
    @ApiModelProperty(value = "多语言消息id")
    @TableId(value = "message_lang_id", type = IdType.ASSIGN_ID)
    private Long messageLangId;

    /**
    * 消息id
    */
    @ApiModelProperty(value = "消息id")
    private Long messageId;

    /**
    * 推送消息的语言版本
    */
    @ApiModelProperty(value = "推送消息的语言版本")
    private String lang;

    /**
    * 模板标题
    */
    @ApiModelProperty(value = "模板标题")
    private String msgTitle;

    /**
    * 模板内容
    */
    @ApiModelProperty(value = "模板内容")
    private String msgContent;

}
