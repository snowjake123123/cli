package com.huake.erp.mail.api.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮件联系人DTO
 * 
 * @author 杨海生
 * @since 2026-03-05
 */
@Data
@ApiModel(value = "MailContactsDto", description = "邮件联系人DTO")
public class MailContactsDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;

    @ApiModelProperty(value = "邮箱ID")
    private Long mailId;

    @ApiModelProperty(value = "地址类型 1-收件人 2-抄送人 3-密送人")
    private Integer contactType;

    @ApiModelProperty(value = "邮箱地址")
    private String contactAddress;

    @ApiModelProperty(value = "别名")
    private String contactAlias;
}
