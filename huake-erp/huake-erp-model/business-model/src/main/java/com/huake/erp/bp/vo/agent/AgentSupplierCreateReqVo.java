package com.huake.erp.bp.vo.agent;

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

/**
 * AI Agent 新建供货商请求
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentSupplierCreateReqVo", description = "AI Agent 新建供货商请求")
public class AgentSupplierCreateReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("供货商名称（也可放在 fields.supplierName）")
    private String supplierName;

    @ApiModelProperty("简称")
    private String supplierShortName;

    @ApiModelProperty("等级 1-5")
    @Min(value = 1, message = "supplierLevel 范围1-5")
    @Max(value = 5, message = "supplierLevel 范围1-5")
    private Integer supplierLevel;

    @ApiModelProperty("官网")
    @AgentMask(AgentSensitiveType.URL)
    private String supplierWebsite;

    @ApiModelProperty("主营产品，多个逗号分隔")
    private String mainProduct;

    @ApiModelProperty("国家")
    private String countryName;

    @ApiModelProperty("经营地址")
    @AgentMask(AgentSensitiveType.ADDRESS)
    private String businessAddress;

    @ApiModelProperty("公司总机")
    @AgentMask(AgentSensitiveType.PHONE)
    private String telephone;

    @ApiModelProperty("统一社会信用代码")
    @AgentMask(AgentSensitiveType.TAX_NO)
    private String certificatesNo;

    @ApiModelProperty("联系人姓名")
    private String contactName;

    @ApiModelProperty("联系人邮箱")
    @AgentMask(AgentSensitiveType.EMAIL)
    private String contactEmail;

    @ApiModelProperty("字段：键为 jiufire meta fields supplier.create 列出的 key，值为文本（选项字段可传名称或编码）")
    private Map<String, String> fields;
}
