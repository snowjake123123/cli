package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 重新匹配外部联系人档案请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ExternalCustomerRematchReqVo {

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerRematchReqVo.orgBindId}")
    private Long orgBindId;

    @ApiModelProperty(value = "企微外部联系人ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerRematchReqVo.externalCustomerId}")
    private Long externalCustomerId;
}
