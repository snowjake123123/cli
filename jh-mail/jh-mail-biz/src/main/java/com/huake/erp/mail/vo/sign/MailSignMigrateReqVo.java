package com.huake.erp.mail.vo.sign;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 邮件签按钮迁移请求参数
 */
@Data
@ApiModel(value = "MailSignMigrateReqVo", description = "邮件签名迁移请求参数")
public class MailSignMigrateReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "要迁移的签名ID集合", required = true)
    @NotEmpty(message = "{NotEmpty.MailSignMigrateReqVo.signIds}")
    private List<Long> signIds;

    @ApiModelProperty(value = "目标账号ID", required = true)
    @NotNull(message = "{NotNull.MailSignMigrateReqVo.targetAccountId}")
    private Long targetAccountId;

    @ApiModelProperty(value = "是否保留原账号下的签名 (true:保留, false:不保留)", required = true)
    private Boolean isKeep;
}
