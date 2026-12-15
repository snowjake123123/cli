package com.huake.erp.mail.vo.sign;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Set;

/**
 * 邮件签名迁移响应参数
 */
@Data
@ApiModel(value = "MailSignMigrateRespVo", description = "邮件签名迁移响应结果")
public class MailSignMigrateRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "迁移成功数量")
    private Integer successCount = 0;

    @ApiModelProperty(value = "迁移失败数量")
    private Integer failCount = 0;

    @ApiModelProperty(value = "失败签名名称集合（例如：['签名1', '签名2']")
    private Set<String> failSigns;
}
