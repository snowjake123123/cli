package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 企业微信ResignationHandoverRetryItemReqVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ResignationHandoverRetryItemReqVo {
    /**
     * 离职继承客户明细ID。
     */
    @ApiModelProperty(value = "离职继承明细ID", required = true)
    @NotNull(message = "{NotNull.ResignationHandoverRetryItemReqVo.handoverDetailId}")
    private Long handoverDetailId;
    /**
     * 可选的新接替企微员工ID；为空时沿用原接替人。
     */
    @ApiModelProperty("新的接替企微员工ID")
    private Long takeoverInternalUserId;
}
