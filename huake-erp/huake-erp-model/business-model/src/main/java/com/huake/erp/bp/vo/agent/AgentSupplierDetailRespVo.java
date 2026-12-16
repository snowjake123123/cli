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
import java.util.List;

/**
 * AI Agent 供货商详情
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentSupplierDetailRespVo", description = "AI Agent 供货商详情")
public class AgentSupplierDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("供货商ID")
    private Long supplierId;

    @ApiModelProperty("供货商编号")
    private String supplierCode;

    @ApiModelProperty("供货商名称")
    @AgentMask(AgentSensitiveType.DISPLAY_NAME)
    private String supplierName;

    @ApiModelProperty("简称")
    @AgentMask(AgentSensitiveType.DISPLAY_NAME)
    private String supplierShortName;

    @ApiModelProperty("等级 1-5")
    private Integer supplierLevel;

    @ApiModelProperty("官网")
    @AgentMask(AgentSensitiveType.URL)
    private String supplierWebsite;

    @ApiModelProperty("企业类型")
    private String companyTypeName;

    @ApiModelProperty("经营类型")
    private String operateTypeName;

    @ApiModelProperty("主营产品")
    private String mainProduct;

    @ApiModelProperty("分管人")
    private String chargeUserNames;

    @ApiModelProperty("国家")
    private String countryName;

    @ApiModelProperty("省份/州")
    private String provinceName;

    @ApiModelProperty("城市")
    private String cityName;

    @ApiModelProperty("经营地址")
    @AgentMask(AgentSensitiveType.ADDRESS)
    private String businessAddress;

    @ApiModelProperty("公司总机")
    @AgentMask(AgentSensitiveType.PHONE)
    private String telephone;

    @ApiModelProperty("统一社会信用代码")
    @AgentMask(AgentSensitiveType.TAX_NO)
    private String certificatesNo;

    @ApiModelProperty("付款条件")
    @AgentMask(AgentSensitiveType.TEXT)
    private String paymentTerms;

    @ApiModelProperty("创建人")
    private String createName;

    @ApiModelProperty("创建时间")
    private String createTime;

    @ApiModelProperty("联系人（最多5个）")
    private List<AgentSupplierContactRespVo> contacts;
}
