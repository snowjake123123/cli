package com.huake.erp.product.vo.agent;

import com.huake.erp.model.base.vo.agent.AgentPageReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 产品列表请求
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "AgentProductPageReqVo", description = "AI Agent 产品列表请求")
public class AgentProductPageReqVo extends AgentPageReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("产品分类ID")
    private Long categoryId;
}
