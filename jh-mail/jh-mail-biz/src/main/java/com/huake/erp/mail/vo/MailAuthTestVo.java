package com.huake.erp.mail.vo;

import com.huake.erp.mail.api.enums.MailReceiveProtocolEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 邮箱账号授权信息
 *
 * @author xiaokang
 * @since 2023-02-02
 */
@Getter
@Setter
@ApiModel(value = "MailAuthTestVo", description = "接收邮件vo")
public class MailAuthTestVo {

    @ApiModelProperty("邮箱发送服务器地址")
    @NotBlank(message = "{NotBlank.MailAuthTestVo.smtpHost}")
    private String smtpHost;

    @ApiModelProperty("邮箱发送服务器端口号")
    @NotNull(message = "{NotNull.MailAuthTestVo.smtpPort}")
    private Integer smtpPort;


    @ApiModelProperty("邮箱接收服务器地址")
    @NotBlank(message = "{NotBlank.MailAuthTestVo.receiveHost}")
    private String receiveHost;

    @ApiModelProperty("邮箱接收服务器端口")
    @NotNull(message = "{NotNull.MailAuthTestVo.receivePort}")
    private Integer receivePort;

    /**
     * @see MailReceiveProtocolEnum
     */
    @ApiModelProperty("邮件协议")
    @NotBlank(message = "{NotBlank.MailAuthTestVo.protocol}")
    private String protocol;

    @ApiModelProperty("收件人邮箱账号")
    @NotBlank(message = "{NotBlank.MailAuthTestVo.mailAccount}")
    private String mailAccount;

    @ApiModelProperty("邮箱账号密码或授权码")
    @NotBlank(message = "{NotBlank.MailAuthTestVo.mailPass}")
    private String mailPass;

    @ApiModelProperty("smtp使用SSL安全连接")
    private Boolean smtpEnableSsl;

    @ApiModelProperty("pop使用SSL安全连接")
    private Boolean popEnableSsl;

    @ApiModelProperty("imap使用SSL安全连接")
    private Boolean imapEnableSsl;

    @ApiModelProperty("smtp-ssl类型 SSL/TLS、STARTTLS")
    private String smtpSslType;
}
