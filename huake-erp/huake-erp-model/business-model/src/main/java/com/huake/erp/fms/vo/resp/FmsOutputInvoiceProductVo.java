package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-08-11
 */
@Data
@ApiModel(value = "FmsOutputInvoiceProductVo", description = "销项发票-产品信息")
public class FmsOutputInvoiceProductVo {

    @ApiModelProperty(value = "产品id")
    private Long productId;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "产品中文名称")
    private String pdCnName;

    @ApiModelProperty(value = "产品英文名称")
    private String pdEnName;

    @ApiModelProperty(value = "产品中文规格")
    private String specsCnName;

    @ApiModelProperty(value = "产品英文规格")
    private String specsEnName;

    @ApiModelProperty(value = "产品中文型号")
    private String pdCnModel;

    @ApiModelProperty(value = "产品英文型号")
    private String pdEnModel;

    @ApiModelProperty(value = "产品单位名称")
    private String meterUnitName;

    @ApiModelProperty(value = "产品单位符号")
    private String meterUnitSymbol;

    @ApiModelProperty(value = "标品数量")
    private BigDecimal standardCount;

    @ApiModelProperty(value = "赠品数量")
    private BigDecimal giveawayCount;

    @ApiModelProperty(value = "产品单价")
    private BigDecimal pdUnitPrice;

    @ApiModelProperty(value = "产品本位币单价")
    private BigDecimal baseCurrencyPdUnitPrice;

    @ApiModelProperty(value = "产品金额")
    private BigDecimal pdAmount;

    @ApiModelProperty(value = "本位币金额")
    private BigDecimal pdBaseCurrencyAmount;

    @ApiModelProperty(value = "产品本位币单价")
    private BigDecimal pdBaseCurrencyUnitAmount;

    @ApiModelProperty(value = "默认税率id")
    private Long defaultBaseDataId;

    @ApiModelProperty(value = "默认税率")
    private BigDecimal defaultTaxRate;

    @ApiModelProperty(value = "默认税率")
    private String defaultTaxRateCnName;

    @ApiModelProperty(value = "排序")
    private Integer sort;

}
