package com.huake.erp.mail.vo.sign;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮件签名变量(MailSignVariable)实体类
 *
 * @author sunxk
 * @since 2023-09-21
 */

@Getter
@Setter
@ToString
@AllArgsConstructor
@ApiModel(value = "MailSignVariable", description = "邮件签名变量")
public class MailSignVariableVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 443391167171058658L;

    @ApiModelProperty("变量名称")
    private String variableName;

    @ApiModelProperty("变量字段")
    private String variableField;

    @ApiModelProperty("变量语言 0-中文 1-英文")
    private Integer variableLang;


}

