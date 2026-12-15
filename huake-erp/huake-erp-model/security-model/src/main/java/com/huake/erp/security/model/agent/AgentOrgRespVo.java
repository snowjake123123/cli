package com.huake.erp.security.model.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 令牌账号可选的组织
 *
 * @author kian
 * @since 2026-10-26
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentOrgRespVo", description = "AI Agent 令牌账号可选的组织")
public class AgentOrgRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("组织ID")
    private String orgId;

    @ApiModelProperty("令牌所属的组织用户ID：CLI 据此判断本机是否已有同组织同用户的令牌")
    private String userId;

    @ApiModelProperty("组织名称")
    private String orgName;

    @ApiModelProperty("租户名称")
    private String tenantName;

    @ApiModelProperty("是否账号默认组织")
    private Boolean defaultOrg;

    @ApiModelProperty("是否可用：用户已启用且已授权 AI Agent 服务")
    private Boolean authorized;

    @ApiModelProperty("状态 AVAILABLE可用 USER_DISABLED用户已禁用 ORG_DISABLED组织或租户已停用 NOT_AUTHORIZED未授权AI Agent服务")
    private String status;

    @ApiModelProperty("不可用原因")
    private String message;
}
