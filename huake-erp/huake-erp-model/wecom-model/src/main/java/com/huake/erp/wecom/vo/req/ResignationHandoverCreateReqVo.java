package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 企业微信ResignationHandoverCreateReqVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ResignationHandoverCreateReqVo {
    /**
     * ERP组织与企微组织绑定ID。
     */
    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.ResignationHandoverCreateReqVo.orgBindId}")
    private Long orgBindId;

    /**
     * 离职企微员工ID。
     */
    @ApiModelProperty(value = "离职企微员工ID", required = true)
    @NotNull(message = "{NotNull.ResignationHandoverCreateReqVo.handoverInternalUserId}")
    private Long handoverInternalUserId;
    /**
     * 全部待交接客户的接替企微员工ID。
     */
    @ApiModelProperty(value = "接替企微员工ID", required = true)
    @NotNull(message = "{NotNull.ResignationHandoverCreateReqVo.takeoverInternalUserId}")
    private Long takeoverInternalUserId;
}
