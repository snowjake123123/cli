package com.huake.erp.crm.vo.agent;

import com.huake.erp.model.base.agent.desens.AgentMask;
import com.huake.erp.model.base.agent.desens.AgentSensitiveType;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 客户列表项
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentCustomerListRespVo", description = "AI Agent 客户列表项")
public class AgentCustomerListRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("客户ID")
    private Long customerId;

    @ApiModelProperty("客户编号")
    private String customerCode;

    @ApiModelProperty("客户名称")
    @AgentMask(AgentSensitiveType.DISPLAY_NAME)
    private String customerName;

    @ApiModelProperty("客户简称")
    @AgentMask(AgentSensitiveType.DISPLAY_NAME)
    private String customerShortName;

    @ApiModelProperty("成交状态 code")
    private String dealStatus;

    @ApiModelProperty("成交状态")
    private String dealStatusName;

    @ApiModelProperty("跟进状态")
    private String traceStatusName;

    @ApiModelProperty("客户等级")
    private Integer customerLevel;

    @ApiModelProperty("客户类型")
    private String customerTypeName;

    @ApiModelProperty("国家")
    private String countryName;

    @ApiModelProperty("分管人")
    private String chargeUserNames;

    @ApiModelProperty("所在池：私海 / 公海")
    private String poolStatus;

    @ApiModelProperty("最近联系时间")
    private String contactTime;
}
