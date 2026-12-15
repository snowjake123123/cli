package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 接入前检测企微可信域名验证文件请求。
 *
 * @author sunxk
 * @since 2026-08-20
 */
@Data
public class OnboardingDomainVerificationVerifyReqVo {

    @ApiModelProperty(value = "企微可信域名验证记录ID", required = true)
    @NotNull(message = "{NotNull.OnboardingDomainVerificationVerifyReqVo.verificationId}")
    private Long verificationId;
}
