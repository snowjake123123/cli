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
import java.util.List;

/**
 * AI Agent 邮件详情
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentMailDetailRespVo", description = "AI Agent 邮件详情")
public class AgentMailDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("邮件ID")
    private Long mailId;

    @ApiModelProperty("邮箱账号ID")
    private Long accountId;

    @ApiModelProperty("主题")
    @AgentMask(AgentSensitiveType.TEXT)
    private String subject;

    @ApiModelProperty("发件人")
    @AgentMask(AgentSensitiveType.DISPLAY_NAME)
    private String fromName;

    @ApiModelProperty("发件人邮箱")
    @AgentMask(AgentSensitiveType.EMAIL)
    private String fromAddress;

    @ApiModelProperty("收件人")
    @AgentMask(AgentSensitiveType.TEXT)
    private String toAddresses;

    @ApiModelProperty("抄送")
    @AgentMask(AgentSensitiveType.TEXT)
    private String ccAddresses;

    @ApiModelProperty("收发时间")
    private String time;

    @ApiModelProperty("是否草稿")
    private Boolean draft;

    @ApiModelProperty("正文纯文本（服务端已先脱敏再截断，完整正文模式同样脱敏）")
    @AgentMask(AgentSensitiveType.MAIL_BODY)
    private String bodyText;

    @ApiModelProperty("正文是否被截断")
    private Boolean truncated;

    @ApiModelProperty("附件清单")
    private List<AgentMailAttachmentRespVo> attachments;
}
