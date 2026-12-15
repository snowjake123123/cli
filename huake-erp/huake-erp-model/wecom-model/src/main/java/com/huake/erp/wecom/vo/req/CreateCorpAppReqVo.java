package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 创建并绑定企业微信自建应用请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class CreateCorpAppReqVo {
    /**
     * 企业微信企业ID（CorpID）。
     */
    @ApiModelProperty(value = "企业微信CorpID", required = true)
    @NotBlank(message = "{NotBlank.CreateCorpAppReqVo.corpId}")
    private String corpId;
    /**
     * 企业微信自建应用ID（AgentId）。
     */
    @ApiModelProperty(value = "企业微信自建应用AgentId", required = true)
    @NotNull(message = "{NotNull.CreateCorpAppReqVo.agentId}")
    private Long agentId;
    /**
     * 企业微信自建应用Secret，仅用于本次预检和加密保存，不返回且不写入日志。
     */
    @ApiModelProperty(value = "企业微信自建应用Secret", required = true)
    @NotBlank(message = "{NotBlank.CreateCorpAppReqVo.secret}")
    private String secret;

    /**
     * 当前ERP组织已通过公开访问检测的可信域名验证记录。
     */
    @ApiModelProperty(value = "企微可信域名验证记录ID", required = true)
    @NotNull(message = "{NotNull.CreateCorpAppReqVo.verificationId}")
    private Long verificationId;
}
