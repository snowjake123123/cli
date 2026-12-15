package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 设置外部联系人档案主关联请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ExternalCustomerPrimaryRelationReqVo {

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerPrimaryRelationReqVo.orgBindId}")
    private Long orgBindId;

    @ApiModelProperty(value = "企微外部联系人ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerPrimaryRelationReqVo.externalCustomerId}")
    private Long externalCustomerId;

    @ApiModelProperty(value = "关联记录ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerPrimaryRelationReqVo.relationId}")
    private Long relationId;
}
