package com.huake.erp.security.model.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 令牌生成结果（明文仅返回一次）
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentTokenCreateRespVo", description = "AI Agent 令牌生成结果（明文仅返回一次）")
public class AgentTokenCreateRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("令牌ID")
    private Long id;

    @ApiModelProperty("令牌名称")
    private String tokenName;

    @ApiModelProperty("令牌明文，仅此一次返回")
    private String token;

    @ApiModelProperty("令牌前缀")
    private String tokenPrefix;

    @ApiModelProperty("过期时间，空表示永不过期")
    private String expireTime;
}
