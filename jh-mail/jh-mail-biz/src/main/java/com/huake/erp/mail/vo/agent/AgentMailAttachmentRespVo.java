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
 * AI Agent 邮件附件
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentMailAttachmentRespVo", description = "AI Agent 邮件附件")
public class AgentMailAttachmentRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("文件名（已脱敏，只返回名称，不返回下载地址）")
    @AgentMask(AgentSensitiveType.FILE_NAME)
    private String name;
}
