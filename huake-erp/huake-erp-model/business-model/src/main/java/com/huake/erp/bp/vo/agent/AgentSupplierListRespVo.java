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

/**
 * AI Agent 供货商列表项
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentSupplierListRespVo", description = "AI Agent 供货商列表项")
public class AgentSupplierListRespVo implements Serializable {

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

    @ApiModelProperty("分类")
    private String categoryName;

    @ApiModelProperty("分管人")
    private String chargeUserName;

    @ApiModelProperty("主营产品")
    private String mainProduct;

    @ApiModelProperty("官网")
    @AgentMask(AgentSensitiveType.URL)
    private String supplierWebsite;
}
