package com.huake.erp.model.base.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import javax.validation.constraints.NotBlank;

/**
 * AI Agent 字典查询请求
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentDictReqVo", description = "AI Agent 字典查询请求")
public class AgentDictReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "字典名：deal-status、customer-type、customer-level、follow-up-mode、contact-type", required = true)
    @NotBlank(message = "name 不能为空")
    private String name;
}
