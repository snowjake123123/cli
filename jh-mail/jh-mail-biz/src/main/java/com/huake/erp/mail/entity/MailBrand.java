package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Max;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;

/**
 * 邮箱品牌信息表(MailBrand)实体类
 *
 * @author sunxk
 * @since 2023-02-03
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "mail_brand")
@ApiModel(value = "MailBrand", description = "邮箱品牌信息表")
public class MailBrand extends BaseModel {

    @Serial
    private static final long serialVersionUID = 841093126602905866L;

    @ApiModelProperty("邮箱品牌id")
    @TableId
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.MailBrand.id}")
    private Long id;

    @ApiModelProperty("邮箱品牌名称")
    @NotBlank(message = "{NotBlank.MailBrand.brandName}")
    @Size(max = 50, message = "{Size.MailBrand.brandName}")
    private String brandName;

    @ApiModelProperty("smtp发送邮件服务器地址 ")
    @NotBlank(message = "{NotBlank.MailBrand.smtpHost}")
    @Size(max = 50, message = "{Size.MailBrand.smtpHost}")
    private String smtpHost;

    @ApiModelProperty("smtp发送邮件服务器端口")
    @Max(value = 65535, message = "{Max.MailBrand.smtpPort}")
    @NotNull(message = "{NotNull.MailBrand.smtpPort}")
    private Integer smtpPort;

    @ApiModelProperty("smtp使用SSL安全连接")
    private Boolean smtpEnableSsl = false;

    @ApiModelProperty("smtp-ssl类型 SSL/TLS、STARTTLS")
    private String smtpSslType;

    @ApiModelProperty("pop接收邮件服务器地址")
    @Size(max = 50, message = "{Size.MailBrand.popHost}")
    @NotBlank(message = "{NotBlank.MailBrand.popHost}")
    private String popHost;

    @Max(value = 65535, message = "{Max.MailBrand.popPort}")
    @ApiModelProperty("pop接收邮件服务器端口")
    @NotNull(message = "{NotNull.MailBrand.popPort}")
    private Integer popPort;

    @ApiModelProperty("pop使用SSL安全连接")
    private Boolean popEnableSsl = false;

    @Size(max = 50, message = "{Size.MailBrand.imapHost}")
    @ApiModelProperty("imap接收邮件服务器地址")
    private String imapHost;

    @Max(value = 65535, message = "{Max.MailBrand.imapPort}")
    @ApiModelProperty("imap接收邮件服务器端口")
    private Integer imapPort;

    @ApiModelProperty("imap使用SSL安全连接")
    private Boolean imapEnableSsl = false;

    @ApiModelProperty("是否默认邮箱品牌 0是 1否")
    private Integer isDefault;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty("邮件服务器区域：domestic（国内）、overseas（国外）")
    private String mailServerRegion;

    @ApiModelProperty("重试次数：1不自动重试，2网络不稳定可能需要重试，3需要重试")
    private Integer retryCount;

    @ApiModelProperty("是否国外重试：0重试，1不重试")
    private Integer overseasRetryEnabled;


}

