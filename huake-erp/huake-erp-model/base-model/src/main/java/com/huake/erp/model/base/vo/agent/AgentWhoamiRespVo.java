package com.huake.erp.model.base.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 当前身份
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentWhoamiRespVo", description = "AI Agent 当前身份")
public class AgentWhoamiRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("用户ID（字符串，避免精度丢失）")
    private String userId;

    @ApiModelProperty("姓名")
    private String userName;

    @ApiModelProperty("账号ID")
    private String accountId;

    @ApiModelProperty("租户ID")
    private String tenantId;

    @ApiModelProperty("租户名称")
    private String tenantName;

    @ApiModelProperty("组织ID")
    private String orgId;

    @ApiModelProperty("组织名称")
    private String orgName;

    @ApiModelProperty("令牌前缀")
    private String tokenPrefix;

    @ApiModelProperty("令牌过期时间，空表示永不过期")
    private String tokenExpireTime;
}
