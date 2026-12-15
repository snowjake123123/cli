package com.huake.erp.security.model.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 审计记录
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentAuditRespVo", description = "AI Agent 审计记录")
public class AgentAuditRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("记录ID")
    private Long id;

    @ApiModelProperty("操作用户ID")
    private Long userId;

    @ApiModelProperty("操作用户")
    private String userName;

    @ApiModelProperty("Agent名称")
    private String agentName;

    @ApiModelProperty("CLI版本")
    private String cliVersion;

    @ApiModelProperty("令牌前缀")
    private String tokenPrefix;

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

    @ApiModelProperty("结果")
    private String result;

    @ApiModelProperty("错误码")
    private Integer errorCode;

    @ApiModelProperty("错误信息")
    private String errorMsg;

    @ApiModelProperty("入参JSON")
    private String requestDetail;

    @ApiModelProperty("用户原始指令（触发本次操作的用户原话，最多 300 字）")
    private String userPrompt;

    @ApiModelProperty("链路ID")
    private String traceId;

    @ApiModelProperty("客户端IP")
    private String clientIp;

    @ApiModelProperty("耗时毫秒")
    private Integer durationMs;

    @ApiModelProperty("操作时间")
    private String createTime;
}
