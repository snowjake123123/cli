package com.huake.erp.security.model.agent;

import com.huake.erp.security.model.SecurityUserInfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 令牌认证结果
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel(value = "AgentAuthRespDto", description = "AI Agent令牌认证结果")
public class AgentAuthRespDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("令牌ID")
    private Long tokenId;

    @ApiModelProperty("令牌前缀")
    private String tokenPrefix;

    @ApiModelProperty("令牌过期时间（毫秒时间戳，空=永不过期）")
    private Long tokenExpireAt;

    @ApiModelProperty("当前组织下的用户信息")
    private SecurityUserInfo user;
}
