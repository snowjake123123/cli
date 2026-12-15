package com.huake.erp.mail.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * AI Agent 保存邮件草稿请求（不发送）
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentMailDraftReqVo", description = "AI Agent 保存邮件草稿请求（不发送）")
public class AgentMailDraftReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("发件邮箱账号ID；与 from 都不传时同网页取第一个邮箱账号")
    private Long accountId;

    @ApiModelProperty("发件邮箱地址（匹配本人的邮箱账号，与 accountId 二选一）")
    private String from;

    @ApiModelProperty("收件人")
    private List<String> to;

    @ApiModelProperty("抄送")
    private List<String> cc;

    @ApiModelProperty("密送")
    private List<String> bcc;

    @ApiModelProperty("主题")
    private String subject;

    @ApiModelProperty("正文（纯文本）")
    private String bodyText;

    @ApiModelProperty("回复的邮件ID")
    private Long replyToMailId;
}
