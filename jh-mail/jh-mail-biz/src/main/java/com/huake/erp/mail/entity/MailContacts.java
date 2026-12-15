package com.huake.erp.mail.entity;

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

/**
 * 收件邮箱信息-联系人邮箱
 *
 * @author heyangyang
 * @since 2024-03-03
 */
@Getter
@Setter
@EqualsAndHashCode
@ToString
@TableName("mail_contacts")
@ApiModel(value = "MailContacts对象", description = "收件邮箱信息-联系人邮箱")
public class MailContacts implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId
    private Long id;

    /**
     * 邮箱ID
     */
    @ApiModelProperty(value = "邮箱ID")
    private Long mailId;

    /**
     * 地址类型 1-收件人 2-抄送人 3-密送人
     */
    @ApiModelProperty(value = "地址类型 1-收件人 2-抄送人 3-密送人")
    private Integer contactType;

    /**
     * 邮箱地址
     */
    @ApiModelProperty(value = "邮箱地址")
    private String contactAddress;

    /**
     * 别名
     */
    @ApiModelProperty(value = "别名")
    private String contactAlias;


}
