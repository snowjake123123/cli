package com.huake.erp.crm.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 选项
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentOptionRespVo", description = "AI Agent 选项")
public class AgentOptionRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("取值")
    private String value;

    @ApiModelProperty("名称")
    private String name;

    @ApiModelProperty("上级取值（如联系方式所属的跟进方式）")
    private String parentValue;
}
