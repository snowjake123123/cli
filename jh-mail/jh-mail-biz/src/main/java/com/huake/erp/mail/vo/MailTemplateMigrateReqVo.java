package com.huake.erp.mail.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 邮件模板迁移请求参数
 */
@Data
@ApiModel(value = "MailTemplateMigrateReqVo", description = "邮件模板迁移请求参数")
public class MailTemplateMigrateReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "要迁移的模板ID集合", required = true)
    @NotEmpty(message = "{NotEmpty.MailTemplateMigrateReqVo.templateIds}")
    private List<Long> templateIds;

    @ApiModelProperty(value = "目标账号ID", required = true)
    @NotNull(message = "{NotNull.MailTemplateMigrateReqVo.targetAccountId}")
    private Long targetAccountId;

    @ApiModelProperty(value = "是否保留原账号下的模板 (true:保留, false:不保留)", required = true)
    private Boolean isKeep;
}
