package com.huake.erp.model.base.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 写操作字段说明
 *
 * @author kian
 * @since 2026-10-30
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentFieldRespVo", description = "AI Agent 写操作字段说明")
public class AgentFieldRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("字段键（--set 使用）")
    private String key;

    @ApiModelProperty("字段名称")
    private String label;

    @ApiModelProperty("类型：TEXT、NUMBER、DATE、BOOL、OPTION（需匹配字典或档案）")
    private String kind;

    @ApiModelProperty("取值来源，如 国家地区、辅助资料-客户来源")
    private String source;

    @ApiModelProperty("当前组织是否必填")
    private Boolean required;

    @ApiModelProperty("必填依据：页面固定必填、字段配置必录")
    private String requiredBy;

    @ApiModelProperty("不传时采用的默认值")
    private String defaultValue;

    @ApiModelProperty("是否多选（多个值用英文逗号分隔）")
    private Boolean multiple;

    @ApiModelProperty("依赖字段（如 省州依赖国家）")
    private String dependsOn;

    @ApiModelProperty("填写说明")
    private String hint;
}
