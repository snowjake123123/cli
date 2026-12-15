package com.huake.erp.model.base.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * AI Agent 字段校验问题
 *
 * @author kian
 * @since 2026-10-30
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentFieldIssueVo", description = "AI Agent 字段校验问题")
public class AgentFieldIssueVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("字段键（--set 使用）")
    private String key;

    @ApiModelProperty("字段名称")
    private String label;

    @ApiModelProperty("问题类型：MISSING 缺少必填、INVALID 取值无法匹配、HIDDEN 本组织已隐藏、UNKNOWN 不支持的字段")
    private String reason;

    @ApiModelProperty("传入的值")
    private String value;

    @ApiModelProperty("说明")
    private String message;

    @ApiModelProperty("可选值或相近候选（最多 10 个）")
    private List<String> candidates;
}
