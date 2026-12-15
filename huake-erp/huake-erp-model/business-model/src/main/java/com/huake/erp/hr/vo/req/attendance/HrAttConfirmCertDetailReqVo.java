package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 管理端凭证详情请求。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmCertDetailReqVo {
    @NotNull(message = "{NotNull.HrAttConfirmCertDetailReqVo.certId}")
    @ApiModelProperty("凭证ID")
    private Long certId;
}
