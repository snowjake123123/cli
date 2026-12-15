package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * AI Agent 操作审计实体（只增不删）
 *
 * @author kian
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "agent_audit_log")
@ApiModel(value = "AgentAuditLog", description = "AI Agent操作审计")
public class AgentAuditLog extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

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

    @ApiModelProperty("动作，如 customer.create")
    private String action;

    @ApiModelProperty("操作类型 QUERY/PREVIEW/WRITE/CONFIRM_REJECTED")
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

    @ApiModelProperty("用户原始指令")
    private String userPrompt;

    @ApiModelProperty("耗时（毫秒）")
    private Integer durationMs;
}
