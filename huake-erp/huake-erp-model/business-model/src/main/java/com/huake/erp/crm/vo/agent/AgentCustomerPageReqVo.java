package com.huake.erp.crm.vo.agent;

import com.huake.erp.model.base.vo.agent.AgentPageReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 客户列表请求
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "AgentCustomerPageReqVo", description = "AI Agent 客户列表请求")
public class AgentCustomerPageReqVo extends AgentPageReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("范围：mine 我的客户（默认），team 团队客户（数据权限内）")
    private String scope;

    @ApiModelProperty("成交状态 code（jiufire meta dict deal-status）")
    private String dealStatus;

    @ApiModelProperty("客户等级 1-5")
    private Integer customerLevel;

    @ApiModelProperty("客户类型 code（jiufire meta dict customer-type）")
    private String customerType;
}
