package com.huake.erp.security.model.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 令牌管理：当前用户开通状态
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentAssistantStatusRespVo", description = "令牌管理：当前用户开通状态")
public class AgentAssistantStatusRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("是否已授权使用 AI Agent 服务")
    private Boolean authorized;

    @ApiModelProperty("未授权原因")
    private String message;

    @ApiModelProperty("当前组织ID（字符串，避免前端精度丢失）")
    private String orgId;

    @ApiModelProperty("当前组织名称")
    private String orgName;

    @ApiModelProperty("租户名称")
    private String tenantName;

    @ApiModelProperty("有效令牌数量")
    private Integer activeTokenCount;

    @ApiModelProperty("令牌数量上限")
    private Integer maxTokenCount;

    @ApiModelProperty("CLI 安装脚本地址根（install.sh / install.ps1 所在目录）")
    private String cliInstallBaseUrl;

}
