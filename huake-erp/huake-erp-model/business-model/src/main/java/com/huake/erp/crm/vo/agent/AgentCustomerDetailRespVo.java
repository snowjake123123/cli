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
import java.util.List;

/**
 * AI Agent 客户详情
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentCustomerDetailRespVo", description = "AI Agent 客户详情")
public class AgentCustomerDetailRespVo implements Serializable {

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

    @ApiModelProperty("客户类型 code")
    private String customerType;

    @ApiModelProperty("客户类型")
    private String customerTypeName;

    @ApiModelProperty("业务类型")
    private String businessTypeName;

    @ApiModelProperty("国家")
    private String countryName;

    @ApiModelProperty("主营行业（公海入口的公开字段）")
    private List<String> industries;

    @ApiModelProperty("官网")
    @AgentMask(AgentSensitiveType.URL)
    private String website;

    @ApiModelProperty("公司电话")
    @AgentMask(AgentSensitiveType.PHONE)
    private String telephone;

    @ApiModelProperty("经营地址")
    @AgentMask(AgentSensitiveType.ADDRESS)
    private String businessAddress;

    @ApiModelProperty("关注产品")
    private String focusProduct;

    @ApiModelProperty("备注（最多500字）")
    @AgentMask(AgentSensitiveType.TEXT)
    private String remarks;

    @ApiModelProperty("分管人")
    private String chargeUserNames;

    @ApiModelProperty("最近联系时间")
    private String contactTime;

    @ApiModelProperty("创建时间")
    private String createTime;

    @ApiModelProperty("联系人总数")
    private Integer contactCount;

    @ApiModelProperty("联系人（最多5个）")
    private List<AgentContactRespVo> contacts;
}
