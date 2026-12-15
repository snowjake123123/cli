package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-08-05
 */
@Getter
@Setter
@ApiModel("源单卡片-产品详情VO")
public class FmsInvoiceApplicationSourceProductDetailVo implements Serializable {

    @ApiModelProperty(value = "产品明细主键id")
    private Long id;

    @ApiModelProperty(value = "产品ID")
    private Long productId;

    @ApiModelProperty(value = "产品编号")
    private String pdCode;

    @ApiModelProperty(value = "产品名称")
    private String pdCnName;

    @ApiModelProperty(value = "产品名称")
    private String pdEnName;

    @ApiModelProperty(value = "产品型号")
    private String pdCnModel;

    @ApiModelProperty(value = "产品型号")
    private String pdEnModel;

    @ApiModelProperty(value = "产品规格")
    private String specsCnName;

    @ApiModelProperty(value = "产品规格")
    private String specsEnName;

    @ApiModelProperty(value = "单位名称")
    private String meterUnitName;

    @ApiModelProperty(value = "单位符号")
    private String meterUnitSymbol;

    @ApiModelProperty(value = "标品数量")
    private BigDecimal standardCount;

    @ApiModelProperty(value = "赠品数量")
    private BigDecimal giveawayCount;

    @ApiModelProperty(value = "产品数量")
    private BigDecimal pdCount;

    @ApiModelProperty(value = "产品单价")
    private BigDecimal pdUnitPrice;

    @ApiModelProperty(value = "产品金额")
    private BigDecimal pdAmount;

    @ApiModelProperty(value = "本位币金额")
    private BigDecimal pdBaseCurrencyAmount;

    @ApiModelProperty(value = "产品本位币单价")
    private BigDecimal pdBaseCurrencyUnitAmount;

    @ApiModelProperty(value = "分摊费用金额（费用并入产品时记录）")
    private BigDecimal allocatedFee;

    @ApiModelProperty(value = "分摊后总金额（费用并入产品时记录）")
    private BigDecimal allocatedFeePriceTax;

    @ApiModelProperty(value = "出库数量")
    private BigDecimal outboundQuantity;

    @ApiModelProperty(value = "出库金额")
    private BigDecimal outboundAmount;

    @ApiModelProperty(value = "默认税率id")
    private Long defaultBaseDataId;

    @ApiModelProperty(value = "默认税率")
    private BigDecimal defaultTaxRate;

    @ApiModelProperty(value = "默认税率")
    private String defaultTaxRateCnName;

    @ApiModelProperty(value = "排序")
    private Integer sort;
}
