package com.huake.erp.mail.api.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮箱账号设置DTO
 *
 * @author 杨海生
 * @since 2026-03-05
 */
@Data
@ApiModel(value = "MailAccountSettingDto", description = "邮箱账号设置DTO")
public class MailAccountSettingDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("id")
    private Long id;

    @ApiModelProperty("邮箱账号id")
    private Long mailAccountId;

    @ApiModelProperty("邮箱账号")
    private String mailAccount;

    @ApiModelProperty("业务类型 0-限制建档 1-建档例外 2-黑名单 3-自动清理")
    private Integer type;

    @ApiModelProperty("限制建档类型 0-系统预置 1-内部邮箱 2-用户录入")
    private Integer restrictArchiveType;

    @ApiModelProperty("是否内置")
    private Boolean isBuildIn;

    @ApiModelProperty("清理周期")
    private Integer clearCycle;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("所属组织id")
    private Long orgId;
}
