package com.huake.erp.mail.vo.agent;

import com.huake.erp.model.base.agent.desens.AgentMask;
import com.huake.erp.model.base.agent.desens.AgentSensitiveType;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 邮件列表项
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentMailListRespVo", description = "AI Agent 邮件列表项")
public class AgentMailListRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("邮件ID")
    private Long mailId;

    @ApiModelProperty("邮箱账号ID")
    private Long accountId;

    @ApiModelProperty("主题（最多120字）")
    @AgentMask(AgentSensitiveType.TEXT)
    private String subject;

    @ApiModelProperty("发件人")
    @AgentMask(AgentSensitiveType.DISPLAY_NAME)
    private String fromName;

    @ApiModelProperty("发件人邮箱")
    @AgentMask(AgentSensitiveType.EMAIL)
    private String fromAddress;

    @ApiModelProperty("收件人（最多3个）")
    @AgentMask(AgentSensitiveType.TEXT)
    private String toAddresses;

    @ApiModelProperty("收发时间")
    private String time;

    @ApiModelProperty("是否已读")
    private Boolean seen;

    @ApiModelProperty("是否有附件")
    private Boolean hasAttachment;

    @ApiModelProperty("是否草稿")
    private Boolean draft;
}
