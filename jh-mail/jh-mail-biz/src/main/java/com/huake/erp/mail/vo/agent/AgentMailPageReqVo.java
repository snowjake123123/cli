package com.huake.erp.mail.vo.agent;

import com.huake.erp.model.base.vo.agent.AgentPageReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import javax.validation.constraints.NotNull;

/**
 * AI Agent 邮件列表请求
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "AgentMailPageReqVo", description = "AI Agent 邮件列表请求")
public class AgentMailPageReqVo extends AgentPageReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "邮箱账号ID（jiufire mail accounts）", required = true)
    @NotNull(message = "accountId 不能为空")
    private Long accountId;

    @ApiModelProperty("文件夹：inbox（默认）、sent、draft")
    private String folder;

    @ApiModelProperty("只看未读（仅收件箱）")
    private Boolean unread;

    @ApiModelProperty("起始时间 yyyy-MM-dd")
    private String since;
}
