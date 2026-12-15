package com.huake.erp.mail.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Set;

/**
 * 邮件模板迁移响应结果
 */
@Data
@ApiModel(value = "MailTemplateMigrateRespVo", description = "邮件模板迁移响应结果")
public class MailTemplateMigrateRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "迁移成功数量")
    private Integer successCount = 0;

    @ApiModelProperty(value = "迁移失败数量")
    private Integer failCount = 0;

    @ApiModelProperty(value = "失败的模板")
    private Set<String> failTemplates;
}
