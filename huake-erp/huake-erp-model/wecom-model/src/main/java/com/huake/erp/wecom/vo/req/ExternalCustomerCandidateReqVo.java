package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 查询外部联系人档案匹配候选请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ExternalCustomerCandidateReqVo {

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerCandidateReqVo.orgBindId}")
    private Long orgBindId;

    @ApiModelProperty(value = "企微外部联系人ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerCandidateReqVo.externalCustomerId}")
    private Long externalCustomerId;
}
