package com.huake.erp.mail.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import javax.validation.constraints.NotNull;

/**
 * AI Agent 邮件详情请求
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentMailDetailReqVo", description = "AI Agent 邮件详情请求")
public class AgentMailDetailReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "邮件ID", required = true)
    @NotNull(message = "mailId 不能为空")
    private Long mailId;

    @ApiModelProperty("是否返回完整正文，默认只返回前4000字")
    private Boolean full;
}
