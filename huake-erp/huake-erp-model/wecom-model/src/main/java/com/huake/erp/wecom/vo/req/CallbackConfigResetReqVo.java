package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 重置企微回调凭证请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class CallbackConfigResetReqVo {

    @ApiModelProperty(value = "企微应用配置ID", required = true)
    @NotNull(message = "{NotNull.CallbackConfigResetReqVo.corpAppId}")
    private Long corpAppId;
}
