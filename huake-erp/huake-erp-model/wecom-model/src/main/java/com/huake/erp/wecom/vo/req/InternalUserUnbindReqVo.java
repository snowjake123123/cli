package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 解除企微员工已确认身份绑定请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class InternalUserUnbindReqVo {

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.InternalUserUnbindReqVo.orgBindId}")
    private Long orgBindId;

    @ApiModelProperty(value = "企微员工绑定关系ID", required = true)
    @NotNull(message = "{NotNull.InternalUserUnbindReqVo.internalUserBindId}")
    private Long internalUserBindId;
}
