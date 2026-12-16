package com.huake.erp.product.vo.agent;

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
 * AI Agent 产品货源（产品 × 供货商）
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentProductSupplierRespVo", description = "AI Agent 产品货源（产品 × 供货商）")
public class AgentProductSupplierRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("货源记录ID")
    private Long skuPdId;

    @ApiModelProperty("货源编号")
    private String skuPdCode;

    @ApiModelProperty("供货商ID")
    private Long supplierId;

    @ApiModelProperty("供货商名称")
    @AgentMask(AgentSensitiveType.DISPLAY_NAME)
    private String supplierName;

    @ApiModelProperty("供货关系：主供货商 / 相关供应商 / 生产厂家")
    private String supplierTypeName;

    @ApiModelProperty("厂家货号")
    private String manufacturerNo;

    @ApiModelProperty("生产周期")
    private String productionCycle;

    @ApiModelProperty("供货等级")
    private Integer supplyGrade;

    @ApiModelProperty("补充规格")
    private String replenishSpecs;

    @ApiModelProperty("是否启用")
    private Boolean enabled;
}
