package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 查询企微回调配置请求。
 *
 * @author sunxk
 * @since 2026-08-06
 */
@Data
public class CallbackConfigQueryReqVo {

    /**
     * 企微应用配置主键。
     */
    @ApiModelProperty(value = "企微应用配置ID", required = true)
    @NotNull(message = "{NotNull.CallbackConfigQueryReqVo.corpAppId}")
    private Long corpAppId;
}
