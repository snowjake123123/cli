package com.huake.erp.mail.api.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮箱账号信息DTO
 *
 * @since 2026-03-05
 */
@Data
@ApiModel(value = "MailAccountInfoDto", description = "邮箱账号信息DTO")
public class MailAccountInfoDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("邮箱账号id")
    private Long accountId;

    @ApiModelProperty("邮箱类型")
    private Integer accountType;

    @ApiModelProperty("邮箱账号")
    private String accountNo;

    @ApiModelProperty("分管人id")
    private Long userId;
}
