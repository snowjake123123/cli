package com.huake.erp.model.base.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 预览中采用的默认值
 *
 * @author kian
 * @since 2026-10-30
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentFieldDefaultVo", description = "AI Agent 预览中采用的默认值")
public class AgentFieldDefaultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("字段键（--set 使用）")
    private String key;

    @ApiModelProperty("字段名称")
    private String label;

    @ApiModelProperty("默认值")
    private String value;
}
