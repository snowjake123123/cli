package com.huake.erp.mail.vo.agent;

import com.huake.erp.model.base.vo.agent.AgentPageReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 邮件检索请求（当前用户全部邮箱的收件箱）
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "AgentMailSearchReqVo", description = "AI Agent 邮件检索请求（当前用户全部邮箱的收件箱）")
public class AgentMailSearchReqVo extends AgentPageReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("发件人邮箱")
    private String fromAddress;

    @ApiModelProperty("收件人邮箱")
    private String toAddress;

    @ApiModelProperty("起始时间 yyyy-MM-dd")
    private String since;

    @ApiModelProperty("结束时间 yyyy-MM-dd")
    private String until;
}
