package com.huake.erp.report.vo.resp.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 供货商分析报表
 *
 * @author rex
 * @version 1.0
 * @since 2025-04-23
 */
@Getter
@Setter
@ToString
@ApiModel("供货商分析报表(顶部统计)")
public class PurchaseSupplierAnalysisTotalRespVo extends PurchaseSupplierRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -815985764456665865L;

    /**
     * 采购产品总数。
     */
    @ApiModelProperty("采购产品总数")
    private BigDecimal purchasePdNum = BigDecimal.ZERO;

    /**
     * 采购产品总数同比。
     */
    @ApiModelProperty("采购产品总数同比")
    private BigDecimal purchasePdNumYear = BigDecimal.ZERO;

    /**
     * 采购产品总数环比。
     */
    @ApiModelProperty("采购产品总数环比")
    private BigDecimal purchasePdNumChain = BigDecimal.ZERO;

    /**
     * 采购产品总金额。
     */
    @ApiModelProperty("采购产品总金额")
    private BigDecimal purchasePdAmount = BigDecimal.ZERO;

    /**
     * 采购产品总金额同比。
     */
    @ApiModelProperty("采购产品总金额同比")
    private BigDecimal purchasePdAmountYear = BigDecimal.ZERO;

    /**
     * 采购产品总金额环比。
     */
    @ApiModelProperty("采购产品总金额环比")
    private BigDecimal purchasePdAmountChain = BigDecimal.ZERO;

    /**
     * 平均采购单价。
     */
    @ApiModelProperty("平均采购单价")
    private BigDecimal averagePurchasePrice = BigDecimal.ZERO;

    /**
     * 平均采购单价同比。
     */
    @ApiModelProperty("平均采购单价同比")
    private BigDecimal averagePurchasePriceYear = BigDecimal.ZERO;

    /**
     * 平均采购单价环比。
     */
    @ApiModelProperty("平均采购单价环比")
    private BigDecimal averagePurchasePriceChain = BigDecimal.ZERO;

    /**
     * 采购订单本位币总额，主单金额仅累计一次。
     */
    @ApiModelProperty("采购订单本位币总额，主单金额仅累计一次")
    private BigDecimal purchaseOrderTotal;

    /**
     * 有效采购订单去重数量。
     */
    @ApiModelProperty("有效采购订单去重数量")
    private Long purchaseOrderCount;

    /**
     * 平均订单本位币金额，保留两位小数，无订单为 null。
     */
    @ApiModelProperty("平均订单本位币金额，保留两位小数，无订单为 null")
    private BigDecimal averageOrderAmount;

    /**
     * 销售售后服务单去重数量。
     */
    @ApiModelProperty("销售售后服务单去重数量")
    private Long salesAfterSalesOrderCount;
}
