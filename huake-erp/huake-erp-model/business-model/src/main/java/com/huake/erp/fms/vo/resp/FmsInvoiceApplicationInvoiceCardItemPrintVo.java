package com.huake.erp.fms.vo.resp;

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
public class FmsInvoiceApplicationInvoiceCardItemPrintVo implements Serializable {


    @ApiModelProperty(value = "源单据编号（销售订单号），冗余自所属开票内容卡片，供打印模板逐行展示")
    private String sourceOrderNo;

    @ApiModelProperty(value = "源单据本位币金额，冗余自所属开票内容卡片，供打印模板逐行展示")
    private BigDecimal sourceOrderBaseAmount;

    @ApiModelProperty(value = "源单据申请开票金额，冗余自所属开票内容卡片，供打印模板逐行展示")
    private BigDecimal sourceOrderApplyAmount;

    @ApiModelProperty(value = "项目名称")
    private String invoiceItemName;

    @ApiModelProperty(value = "开票单位")
    private String invoiceUnit;

    @ApiModelProperty(value = "开票数量")
    private BigDecimal invoiceCount;

    @ApiModelProperty(value = "开票单价")
    private BigDecimal invoiceUnitPricePointTwo;

    @ApiModelProperty(value = "税率")
    private BigDecimal taxRate;

    @ApiModelProperty(value = "税率")
    private String taxRateCnName;

    @ApiModelProperty(value = "税额")
    private BigDecimal taxAmount;

    @ApiModelProperty(value = "金额（不含税）")
    private BigDecimal totalPriceTax;

    @ApiModelProperty(value = "价税合计 = 金额 + 税额")
    private BigDecimal priceTax;
}
