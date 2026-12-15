package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 邮件收件人智能联想表
 *
 * @author 杨海生
 * @since 2026-02-10
 */
@Getter
@Setter
@EqualsAndHashCode
@ToString
@TableName("mail_recipients_suggest")
@ApiModel(value = "MailRecipientsSuggest对象", description = "邮件收件人智能联想表")
public class MailRecipientsSuggest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "邮箱账号ID")
    @TableField("account_id")
    private Long accountId;

    @ApiModelProperty(value = "联系人邮箱")
    @TableField("contact_address")
    private String contactAddress;

    @ApiModelProperty(value = "联系人昵称")
    @TableField("contact_alias")
    private String contactAlias;

    @ApiModelProperty(value = "昵称全拼")
    @TableField("contact_alias_pinyin")
    private String contactAliasPinyin;

    @ApiModelProperty(value = "昵称拼音首字母")
    @TableField("contact_alias_pinyin_first")
    private String contactAliasPinyinFirst;

    @ApiModelProperty(value = "最后交互时间")
    @TableField("send_date")
    private LocalDateTime sendDate;

}
