package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 企业微信UpdateCredentialReqVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class UpdateCredentialReqVo {
    /**
     * 企微应用配置ID。
     */
    @ApiModelProperty(value = "企微应用配置ID", required = true)
    @NotNull(message = "{NotNull.UpdateCredentialReqVo.corpAppId}")
    private Long corpAppId;
    /**
     * 新的自建应用Secret，服务端会立即校验有效性。
     */
    @ApiModelProperty(value = "企业微信自建应用Secret", required = true)
    @NotBlank(message = "{NotBlank.UpdateCredentialReqVo.secret}")
    private String secret;
}
