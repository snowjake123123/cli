package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 查询外部联系人档案关联请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ExternalCustomerRelationListReqVo {

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerRelationListReqVo.orgBindId}")
    private Long orgBindId;

    @ApiModelProperty(value = "企微外部联系人ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerRelationListReqVo.externalCustomerId}")
    private Long externalCustomerId;

    @ApiModelProperty(value = "档案类型：CUSTOMER、SUPPLIER、CARRIER、PROVIDER", required = true)
    @NotBlank(message = "{NotBlank.ExternalCustomerRelationListReqVo.archiveType}")
    private String archiveType;
}
