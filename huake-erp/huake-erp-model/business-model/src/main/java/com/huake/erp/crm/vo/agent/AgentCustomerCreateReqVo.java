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
import java.util.Map;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.Size;

/**
 * AI Agent 新建客户请求
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentCustomerCreateReqVo", description = "AI Agent 新建客户请求")
public class AgentCustomerCreateReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("客户名称（也可放在 fields.customerName）")
    @Size(max = 200, message = "customerName 最多200字")
    private String customerName;

    @ApiModelProperty("客户简称")
    private String customerShortName;

    @ApiModelProperty("客户等级 1-5")
    @Min(value = 1, message = "customerLevel 范围1-5")
    @Max(value = 5, message = "customerLevel 范围1-5")
    private Integer customerLevel;

    @ApiModelProperty("成交状态 code（jiufire meta dict deal-status）")
    private String dealStatus;

    @ApiModelProperty("客户类型 code（jiufire meta dict customer-type）")
    private String customerType;

    @ApiModelProperty("国家")
    private String countryName;

    @ApiModelProperty("官网")
    @AgentMask(AgentSensitiveType.URL)
    private String website;

    @ApiModelProperty("公司电话")
    @AgentMask(AgentSensitiveType.PHONE)
    private String telephone;

    @ApiModelProperty("经营地址")
    @AgentMask(AgentSensitiveType.ADDRESS)
    private String businessAddress;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("首要联系人姓名（也可放在 fields.contactName）")
    private String contactName;

    @ApiModelProperty("首要联系人邮箱")
    @AgentMask(AgentSensitiveType.EMAIL)
    private String contactEmail;

    @ApiModelProperty("字段：键为 jiufire meta fields 列出的 key，值为文本（选项字段可传名称或编码）")
    private Map<String, String> fields;
}
