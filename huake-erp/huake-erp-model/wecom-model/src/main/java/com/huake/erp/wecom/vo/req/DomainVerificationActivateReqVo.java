package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 检测并启用可信域名请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class DomainVerificationActivateReqVo {

    @ApiModelProperty(value = "企微应用配置ID", required = true)
    @NotNull(message = "{NotNull.DomainVerificationActivateReqVo.corpAppId}")
    private Long corpAppId;

    @ApiModelProperty(value = "可信域名验证记录ID", required = true)
    @NotNull(message = "{NotNull.DomainVerificationActivateReqVo.verificationId}")
    private Long verificationId;
}
