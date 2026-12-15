package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 查询企微内部员工详情请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class InternalUserDetailReqVo {

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.InternalUserDetailReqVo.orgBindId}")
    private Long orgBindId;

    @ApiModelProperty(value = "企微内部员工ID", required = true)
    @NotNull(message = "{NotNull.InternalUserDetailReqVo.internalUserId}")
    private Long internalUserId;
}
