package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 企业微信ResignationHandoverPrecheckReqVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ResignationHandoverPrecheckReqVo {
    /**
     * ERP组织与企微组织绑定ID。
     */
    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.ResignationHandoverPrecheckReqVo.orgBindId}")
    private Long orgBindId;

    /**
     * 已离职且已手工匹配、已确认绑定的企微员工ID。
     */
    @ApiModelProperty(value = "离职企微员工ID", required = true)
    @NotNull(message = "{NotNull.ResignationHandoverPrecheckReqVo.handoverInternalUserId}")
    private Long handoverInternalUserId;
    /**
     * 全部待交接客户的接替企微员工ID。
     */
    @ApiModelProperty(value = "接替企微员工ID", required = true)
    @NotNull(message = "{NotNull.ResignationHandoverPrecheckReqVo.takeoverInternalUserId}")
    private Long takeoverInternalUserId;
}
