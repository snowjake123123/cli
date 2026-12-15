package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 取消企微员工手工匹配请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class InternalUserUnmatchReqVo {

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.InternalUserUnmatchReqVo.orgBindId}")
    private Long orgBindId;

    @ApiModelProperty(value = "企微员工绑定关系ID", required = true)
    @NotNull(message = "{NotNull.InternalUserUnmatchReqVo.internalUserBindId}")
    private Long internalUserBindId;
}
