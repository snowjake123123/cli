package com.huake.erp.mail.api.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 邮箱品牌DTO
 *
 * @author 杨海生
 * @since 2025-07-24
 */
@Data
@ApiModel(value = "MailBrandDto", description = "邮箱品牌DTO")
public class MailBrandDto implements Serializable {

    @ApiModelProperty("邮箱品牌id")
    private Long id;

    @ApiModelProperty("邮箱品牌名称")
    private String brandName;

    @ApiModelProperty("smtp发送邮件服务器地址")
    private String smtpHost;

    @ApiModelProperty("smtp发送邮件服务器端口")
    private Integer smtpPort;

    @ApiModelProperty("smtp使用SSL安全连接")
    private Boolean smtpEnableSsl;

    @ApiModelProperty("smtp-ssl类型 SSL/TLS、STARTTLS")
    private String smtpSslType;

    @ApiModelProperty("pop接收邮件服务器地址")
    private String popHost;

    @ApiModelProperty("pop接收邮件服务器端口")
    private Integer popPort;

    @ApiModelProperty("pop使用SSL安全连接")
    private Boolean popEnableSsl;

    @ApiModelProperty("imap接收邮件服务器地址")
    private String imapHost;

    @ApiModelProperty("imap接收邮件服务器端口")
    private Integer imapPort;

    @ApiModelProperty("imap使用SSL安全连接")
    private Boolean imapEnableSsl;

    @ApiModelProperty("是否默认邮箱品牌 0是 1否")
    private Integer isDefault;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty("逻辑删除标志")
    private Integer deleteFlag;

    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("创建人")
    private Long createBy;
}
