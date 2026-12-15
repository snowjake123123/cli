package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 解绑 ERP 组织与企微组织请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class OrgBindUnbindReqVo {

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.OrgBindUnbindReqVo.orgBindId}")
    private Long orgBindId;
}
