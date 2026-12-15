package com.huake.erp.model.edm.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * EDM邮箱账号测试vo
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@Getter
@Setter
@ToString
@ApiModel(value = "EdmMailAuthTestVo", description = "EDM邮箱账号测试vo")
public class EdmMailAuthTestVo {

    @ApiModelProperty("邮箱发送服务器地址")
    @NotBlank(message = "{NotBlank.EdmMailAuthTestVo.smtpHost}")
    private String smtpHost;

    @ApiModelProperty("邮箱发送服务器端口号")
    @NotNull(message = "{NotNull.EdmMailAuthTestVo.smtpPort}")
    private Integer smtpPort;

    @ApiModelProperty("邮箱接收服务器地址")
    private String imapHost;

    @ApiModelProperty("邮箱接收服务器端口号")
    private Integer imapPort;

    @ApiModelProperty("邮箱接收服务器是否使用SSL安全连接")
    private Boolean imapEnableSsl;

    @ApiModelProperty("收件人邮箱账号")
    @NotBlank(message = "{NotBlank.EdmMailAuthTestVo.mailAccount}")
    private String mailAccount;

    @ApiModelProperty("邮箱账号密码或授权码")
    @NotBlank(message = "{NotBlank.EdmMailAuthTestVo.mailPass}")
    private String mailPass;

    @ApiModelProperty("smtp使用SSL安全连接")
    private Boolean smtpEnableSsl;

    @ApiModelProperty("smtp-ssl类型 SSL/TLS、STARTTLS")
    private String smtpSslType;

}
