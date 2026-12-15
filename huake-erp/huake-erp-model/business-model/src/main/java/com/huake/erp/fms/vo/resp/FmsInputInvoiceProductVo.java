package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-08-29
 */
@Data
@ApiModel(value = "FmsInputInvoiceProductVo", description = "进项发票-产品信息")
public class FmsInputInvoiceProductVo {

    @ApiModelProperty("产品id")
    private Long productId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    @ApiModelProperty("产品英文名称")
    private String pdEnName;

    @ApiModelProperty("产品中文规格")
    private String specsCnName;

    @ApiModelProperty("产品英文规格")
    private String specsEnName;

    @ApiModelProperty("产品中文型号")
    private String pdCnModel;

    @ApiModelProperty("产品英文型号")
    private String pdEnModel;

    @ApiModelProperty("产品单位名称")
    private String meterUnitName;

    @ApiModelProperty("产品单位符号")
    private String meterUnitSymbol;

    @ApiModelProperty("标品数量")
    private BigDecimal standardCount;

    @ApiModelProperty("赠品数量")
    private BigDecimal giveawayCount;

    @ApiModelProperty("产品单价")
    private BigDecimal pdUnitPrice;

    @ApiModelProperty("产品金额")
    private BigDecimal pdAmount;

    @ApiModelProperty("产品本位币金额")
    private BigDecimal pdBaseCurrencyAmount;

    @ApiModelProperty(value = "产品本位币单价")
    private BigDecimal pdBaseCurrencyUnitAmount;

    @ApiModelProperty("分摊费用金额")
    private BigDecimal allocatedFee;

    @ApiModelProperty("分摊后总金额")
    private BigDecimal allocatedFeePriceTax;

    @ApiModelProperty("入库数量")
    private BigDecimal inboundQuantity;

    @ApiModelProperty("入库成本")
    private BigDecimal inboundAmount;

    @ApiModelProperty("排序")
    private Integer sort;
}
