package com.huake.erp.crm.vo.agent;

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
 * AI Agent 跟进记录
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentFollowUpRespVo", description = "AI Agent 跟进记录")
public class AgentFollowUpRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("记录ID")
    private Long id;

    @ApiModelProperty("记录类型 1邮件 2联系记录 3指导建议 4线索跟进")
    private Integer recordType;

    @ApiModelProperty("记录类型名称")
    private String recordTypeName;

    @ApiModelProperty("主题/内容摘要（最多200字）")
    @AgentMask(AgentSensitiveType.TEXT)
    private String subject;

    @ApiModelProperty("联系记录内容（最多500字，仅联系记录）")
    @AgentMask(AgentSensitiveType.TEXT)
    private String content;

    @ApiModelProperty("跟进方式（仅联系记录）")
    private String followUpModeName;

    @ApiModelProperty("联系方式（仅联系记录）")
    private String contactTypeName;

    @ApiModelProperty("联系人")
    @AgentMask(AgentSensitiveType.DISPLAY_NAME)
    private String contactName;

    @ApiModelProperty("跟进人")
    @AgentMask(AgentSensitiveType.DISPLAY_NAME)
    private String followUpName;

    @ApiModelProperty("方向：进 / 出")
    private String direction;

    @ApiModelProperty("时间")
    private String createTime;
}
