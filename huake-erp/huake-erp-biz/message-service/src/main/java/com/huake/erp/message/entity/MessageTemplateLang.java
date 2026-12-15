package com.huake.erp.message.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 消息模板英文表
 *
 * @author heyangyang
 * @since 2025-09-22
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("message_template_lang")
@ApiModel(value = "MessageTemplateLang对象", description = "消息模板英文表")
public class MessageTemplateLang implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 多语言消息id
    */
    @ApiModelProperty(value = "多语言消息id")
    @TableId(value = "template_lang_id", type = IdType.ASSIGN_ID)
    private Long templateLangId;

    /**
    * 消息id
    */
    @ApiModelProperty(value = "消息id")
    private Long templateId;

    /**
    * 推送消息的语言版本
    */
    @ApiModelProperty(value = "推送消息的语言版本")
    private String lang;

    /**
    * 模板标题
    */
    @ApiModelProperty(value = "模板标题")
    private String messageTitle;

    /**
    * 模板内容
    */
    @ApiModelProperty(value = "模板内容")
    private String messageContent;

    /**
    * 创建时间
    */
    @ApiModelProperty(value = "创建时间")
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;


}
