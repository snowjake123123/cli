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
 * 采购订单分析报表总计数据响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-08-01
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单分析报表总计数据响应实体类")
public class PurchaseOrderAnalysisReportTotalRespVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 5983314973884958279L;

    @ApiModelProperty("采购总额")
    private BigDecimal purchaseTotalAmount;

    @ApiModelProperty("采购总额同比")
    private BigDecimal purchaseTotalAmountYoy;

    @ApiModelProperty("采购总额环比")
    private BigDecimal purchaseTotalAmountLty;

    @ApiModelProperty("采购订单总数")
    private Long purchaseOrderTotalCount;

    @ApiModelProperty("采购订单总数同比")
    private BigDecimal purchaseOrderTotalCountYoy;

    @ApiModelProperty("采购订单总数环比")
    private BigDecimal purchaseOrderTotalCountLty;

    @ApiModelProperty("出口采购总额")
    private BigDecimal exportPurchaseTotalAmount;

    @ApiModelProperty("出口采购总额同比")
    private BigDecimal exportPurchaseTotalAmountYoy;

    @ApiModelProperty("出口采购总额环比")
    private BigDecimal exportPurchaseTotalAmountLty;

    @ApiModelProperty("出口采购单数")
    private Long exportPurchaseOrderTotalCount;

    @ApiModelProperty("出口采购单数同比")
    private BigDecimal exportPurchaseOrderTotalCountYoy;

    @ApiModelProperty("出口采购单数环比")
    private BigDecimal exportPurchaseOrderTotalCountLty;

    @ApiModelProperty("内销采购总额")
    private BigDecimal inSalePurchaseTotalAmount;

    @ApiModelProperty("内销采购总额同比")
    private BigDecimal inSalePurchaseTotalAmountYoy;

    @ApiModelProperty("内销采购总额环比")
    private BigDecimal inSalePurchaseTotalAmountLty;

    @ApiModelProperty("内销采购单数")
    private Long inSalePurchaseOrderTotalCount;

    @ApiModelProperty("内销采购单数同比")
    private BigDecimal inSalePurchaseOrderTotalCountYoy;

    @ApiModelProperty("内销采购单数环比")
    private BigDecimal inSalePurchaseOrderTotalCountLty;

    @ApiModelProperty("库存采购总额")
    private BigDecimal inventoryPurchaseTotalAmount;

    @ApiModelProperty("库存采购总额同比")
    private BigDecimal inventoryPurchaseTotalAmountYoy;

    @ApiModelProperty("库存采购总额环比")
    private BigDecimal inventoryPurchaseTotalAmountLty;

    @ApiModelProperty("库存采购单数")
    private Long inventoryPurchaseOrderTotalCount;

    @ApiModelProperty("库存采购单数同比")
    private BigDecimal inventoryPurchaseOrderTotalCountYoy;

    @ApiModelProperty("库存采购单数环比")
    private BigDecimal inventoryPurchaseOrderTotalCountLty;

    @ApiModelProperty("其他采购总额")
    private BigDecimal otherPurchaseTotalAmount;

    @ApiModelProperty("其他采购总额同比")
    private BigDecimal otherPurchaseTotalAmountYoy;

    @ApiModelProperty("其他采购总额环比")
    private BigDecimal otherPurchaseTotalAmountLty;

    @ApiModelProperty("其他采购单数")
    private Long otherPurchaseOrderTotalCount;

    @ApiModelProperty("其他采购单数同比")
    private BigDecimal otherPurchaseOrderTotalCountYoy;

    @ApiModelProperty("其他采购单数环比")
    private BigDecimal otherPurchaseOrderTotalCountLty;

    @ApiModelProperty("合并采购总额")
    private BigDecimal mergePurchaseTotalAmount;

    @ApiModelProperty("合并采购总额同比")
    private BigDecimal mergePurchaseTotalAmountYoy;

    @ApiModelProperty("合并采购总额环比")
    private BigDecimal mergePurchaseTotalAmountLty;

    @ApiModelProperty("合并采购单数")
    private Long mergePurchaseOrderTotalCount;

    @ApiModelProperty("合并采购单数同比")
    private BigDecimal mergePurchaseOrderTotalCountYoy;

    @ApiModelProperty("合并采购单数环比")
    private BigDecimal mergePurchaseOrderTotalCountLty;

}
