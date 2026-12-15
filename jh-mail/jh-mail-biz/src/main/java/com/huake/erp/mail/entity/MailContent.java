package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.mail.enums.MailContentStorageTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;


/**
 * 邮件正文
 *
 * @author xiaokang
 * @since 2024-01-24
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel(value = "MailContent", description = "收件箱邮件正文")
@TableName("mail_content")
public class MailContent implements Serializable {

    @Serial
    private static final long serialVersionUID = -749084349766224487L;

    @TableId
    @ApiModelProperty("邮件id")
    private Long mailId;

    @ApiModelProperty("邮箱账户id")
    private Long accountId;

    @ApiModelProperty("邮件uid")
    private String uid;

    @ApiModelProperty("邮件正文")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String content;

    @ApiModelProperty("存储类型: 0-DB, 1-OSS")
    private MailContentStorageTypeEnum storageType;

    @ApiModelProperty("OSS存储路径")
    private String ossPath;

    @ApiModelProperty("是否开启邮件跟踪")
    @TableField(exist = false)
    private Boolean isTrace = false;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    @TableLogic
    private Integer deleteFlag;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

}
