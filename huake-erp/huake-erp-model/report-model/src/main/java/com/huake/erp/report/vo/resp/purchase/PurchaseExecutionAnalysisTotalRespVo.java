package com.huake.erp.report.vo.resp.purchase;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 采购订单执行分析报表数据响应实体类(顶部订单总统计)
 *
 * @author lw
 * @version 1.0
 * @since 2025-04-08
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单执行分析报表数据响应实体类(顶部订单总统计)")
public class PurchaseExecutionAnalysisTotalRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 26466466117902317L;

    @ApiModelProperty("采购总额")
    private BigDecimal purchaseAmount;

    @ApiModelProperty("采购总额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal purchaseAmountChain;

    @ApiModelProperty("采购总额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal purchaseAmountYear;

    @ApiModelProperty("采购总数")
    private Integer purchaseNum;

    @ApiModelProperty("采购总数环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal purchaseNumChain;

    @ApiModelProperty("采购总数同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal purchaseNumYear;

    @ApiModelProperty("采购单价")
    private BigDecimal purchasePrice;

    @ApiModelProperty("采购单价环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal purchasePriceChain;

    @ApiModelProperty("采购单价同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal purchasePriceYear;

    @ApiModelProperty("待付款金额")
    private BigDecimal unPayAmount;

    @ApiModelProperty("待付款金额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal unPayAmountChain;

    @ApiModelProperty("待付款金额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal unPayAmountYear;

    @ApiModelProperty("待收发票金额")
    private BigDecimal unInvoiceAmount;

    @ApiModelProperty("待收发票金额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal unInvoiceAmountChain;

    @ApiModelProperty("待收发票金额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal unInvoiceAmountYear;
}
