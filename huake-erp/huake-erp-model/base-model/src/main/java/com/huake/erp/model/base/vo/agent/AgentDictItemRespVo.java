package com.huake.erp.model.base.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 字典项
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentDictItemRespVo", description = "AI Agent 字典项")
public class AgentDictItemRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("取值（写入时使用）")
    private String code;

    @ApiModelProperty("名称")
    private String name;

    @ApiModelProperty("上级取值（如联系方式所属跟进方式）")
    private String parentCode;
}
