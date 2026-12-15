package com.huake.erp.model.base.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 字段可选值
 *
 * @author kian
 * @since 2026-10-30
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentFieldOptionRespVo", description = "AI Agent 字段可选值")
public class AgentFieldOptionRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("取值（ID 或编码）")
    private String value;

    @ApiModelProperty("名称")
    private String label;

    @ApiModelProperty("英文名称")
    private String labelEn;
}
