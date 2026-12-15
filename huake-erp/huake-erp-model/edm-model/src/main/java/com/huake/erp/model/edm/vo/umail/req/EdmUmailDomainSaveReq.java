package com.huake.erp.model.edm.vo.umail.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;

/**
 * 域名保存请求
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailDomainSaveReq", description = "域名保存请求")
public class EdmUmailDomainSaveReq implements Serializable {

    @Serial
    private static final long serialVersionUID = 5167124338479027442L;

    @ApiModelProperty("主键ID（更新时必填）")
    private Long id;

    @NotBlank(message = "域名不能为空")
    @ApiModelProperty(value = "域名", required = true)
    private String domain;
}
