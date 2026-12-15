package com.huake.erp.model.base.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 可用命令
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentCapabilityRespVo", description = "AI Agent 可用命令")
public class AgentCapabilityRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("命令组，如 customer")
    private String group;

    @ApiModelProperty("命令，如 customer create")
    private String command;

    @ApiModelProperty("服务端动作，如 customer.create")
    private String action;

    @ApiModelProperty("是否写操作（需预览确认）")
    private Boolean write;

    @ApiModelProperty("说明")
    private String description;
}
