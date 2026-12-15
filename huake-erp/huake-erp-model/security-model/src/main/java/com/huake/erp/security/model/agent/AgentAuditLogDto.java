package com.huake.erp.security.model.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 审计记录（主服务写库、邮件服务经 Feign 传输共用）
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel(value = "AgentAuditLogDto", description = "AI Agent审计记录")
public class AgentAuditLogDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("操作用户ID")
    private Long userId;

    @ApiModelProperty("操作用户姓名")
    private String userName;

    @ApiModelProperty("登录账号ID")
    private Long accountId;

    @ApiModelProperty("令牌ID")
    private Long tokenId;

    @ApiModelProperty("令牌前缀")
    private String tokenPrefix;

    @ApiModelProperty("Agent名称")
    private String agentName;

    @ApiModelProperty("客户端指纹")
    private String clientId;

    @ApiModelProperty("CLI版本")
    private String cliVersion;

    @ApiModelProperty("链路ID")
    private String traceId;

    @ApiModelProperty("客户端IP")
    private String clientIp;

    @ApiModelProperty("动作")
    private String action;

    @ApiModelProperty("操作类型")
    private String operation;

    @ApiModelProperty("目标类型")
    private String targetType;

    @ApiModelProperty("目标ID")
    private Long targetId;

    @ApiModelProperty("目标名称")
    private String targetName;

    @ApiModelProperty("入参JSON（脱敏、截断）")
    private String requestDetail;

    @ApiModelProperty("结果 SUCCESS/FAIL")
    private String result;

    @ApiModelProperty("错误码")
    private Integer errorCode;

    @ApiModelProperty("错误信息")
    private String errorMsg;

    @ApiModelProperty("用户原始指令（触发本次操作的用户原话，最多 300 字）")
    private String userPrompt;

    @ApiModelProperty("耗时（毫秒）")
    private Integer durationMs;
}
