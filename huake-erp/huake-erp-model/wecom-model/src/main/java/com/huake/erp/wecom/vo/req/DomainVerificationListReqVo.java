package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 查询可信域名验证记录请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class DomainVerificationListReqVo {

    @ApiModelProperty(value = "企微应用配置ID", required = true)
    @NotNull(message = "{NotNull.DomainVerificationListReqVo.corpAppId}")
    private Long corpAppId;
}
