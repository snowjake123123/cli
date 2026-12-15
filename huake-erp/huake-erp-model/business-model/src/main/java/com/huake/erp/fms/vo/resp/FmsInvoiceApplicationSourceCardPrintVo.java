package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-05
 */
@Getter
@Setter
@ApiModel("开票申请主表-详情VO")
public class FmsInvoiceApplicationSourceCardPrintVo {


    @ApiModelProperty(value = "源单据编号（出口/内销订单号）")
    private String sourceOrderNo;

    @ApiModelProperty(value = "源单类型：12内销订单 13出口订单")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "源制单人")
    private String sourceCreatorName;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "订单币别")
    private String orderCurrency;

    @ApiModelProperty(value = "本位币金额")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty(value = "本位币别")
    private String baseCurrency;

    @ApiModelProperty(value = "本张卡片申请开票本位币金额")
    private BigDecimal applyInvoiceAmount;

    @ApiModelProperty(value = "费用并入产品（0-否 1-是）")
    private Integer feeMergeProduct;

    @ApiModelProperty(value = "分摊规则（1-按数量比例 2-按金额比例")
    private Integer allocationRule;

    @ApiModelProperty(value = "产品列表")
    private List<FmsInvoiceApplicationSourceProductPrintVo> products;

    @ApiModelProperty(value = "费用列表")
    private List<FmsInvoiceApplicationSourceExpensePrintVo> costs;

    @ApiModelProperty(value = "开票明细")
    private List<FmsInvoiceApplicationInvoiceCardPrintVo> invoiceCards;

}
