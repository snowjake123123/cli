package com.huake.erp.model.edm.vo.umail.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 账号保存请求
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailAccountSaveReq", description = "账号保存请求")
public class EdmUmailAccountSaveReq implements Serializable {

    @Serial
    private static final long serialVersionUID = -986791179875433408L;

    @ApiModelProperty("主键ID（更新时必填）")
    private Long id;

    @NotNull(message = "域名ID不能为空")
    @ApiModelProperty(value = "域名ID", required = true)
    private Long domainId;

    @NotBlank(message = "账号不能为空")
    @ApiModelProperty(value = "账号（不含域名）", required = true)
    private String account;

    @ApiModelProperty(value = "密码", required = true)
    private String pwd;

    @ApiModelProperty("全称")
    private String fullAccount;

    @ApiModelProperty("状态：1正常 0异常")
    private Integer status;
}
