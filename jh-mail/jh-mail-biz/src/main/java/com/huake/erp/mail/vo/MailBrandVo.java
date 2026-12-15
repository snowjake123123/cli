package com.huake.erp.mail.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author xiaokang
 * @since 2023-02-03
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MailBrandVo", description = "MailBrandVo 对象")
public class MailBrandVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6065123028156866342L;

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

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    private Integer deleteFlag;

    @ApiModelProperty(value = "租户id", hidden = true)
    private Long tenantId;

    @ApiModelProperty(value = "创建人", hidden = true)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "更新人", hidden = true)
    private Long updateBy;

    @ApiModelProperty(value = "更新时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("创建人姓名")
    private String createName;

}
