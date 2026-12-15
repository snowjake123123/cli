package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 企业微信InternalUserMatchReqVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class InternalUserMatchReqVo {
    /**
     * ERP组织与企微组织绑定ID。
     */
    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.InternalUserMatchReqVo.orgBindId}")
    private Long orgBindId;
    /**
     * 企微内部员工与ERP用户绑定关系ID。
     */
    @ApiModelProperty(value = "企微员工绑定关系ID", required = true)
    @NotNull(message = "{NotNull.InternalUserMatchReqVo.internalUserBindId}")
    private Long internalUserBindId;
    /**
     * 当前ERP组织内待匹配的用户ID。
     */
    @ApiModelProperty(value = "ERP用户ID", required = true)
    @NotNull(message = "{NotNull.InternalUserMatchReqVo.sysUserId}")
    private Long sysUserId;
}
