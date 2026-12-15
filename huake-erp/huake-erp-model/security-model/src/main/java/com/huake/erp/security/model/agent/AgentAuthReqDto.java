package com.huake.erp.security.model.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 令牌认证请求（服务间内部调用）
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString(exclude = "apiKey")
@ApiModel(value = "AgentAuthReqDto", description = "AI Agent令牌认证请求")
public class AgentAuthReqDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("API令牌明文")
    private String apiKey;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("客户端IP")
    private String clientIp;
}
