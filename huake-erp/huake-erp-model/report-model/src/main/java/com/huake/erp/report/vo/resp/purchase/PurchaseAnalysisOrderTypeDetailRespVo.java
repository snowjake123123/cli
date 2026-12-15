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
 * 采购订单分析报表数据响应实体类(订单类型明细)
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-08
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单分析报表数据响应实体类(订单类型明细)")
public class PurchaseAnalysisOrderTypeDetailRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 657671373530499453L;

    @ApiModelProperty("制单人ID")
    private Long createBy;

    @ApiModelProperty("制单人名称")
    private String createName;

    @ApiModelProperty("所属部门")
    private String deptName;

    @ApiModelProperty("订单总数")
    private Long totalOrder;

    @ApiModelProperty("订单总额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("订单均价")
    private BigDecimal averageOrderPrice;

    @ApiModelProperty("出口采购单数")
    private Long exportTypeNum;

    @ApiModelProperty("出口采购总额")
    private BigDecimal totalExportPurchases;

    @ApiModelProperty("出口采购均价")
    private BigDecimal averageExportPurchasePrice;

    @ApiModelProperty("内销采购单数")
    private Long domesticTypeNum;

    @ApiModelProperty("内销采购总额")
    private BigDecimal totalDomesticPurchases;

    @ApiModelProperty("内销采购均价")
    private BigDecimal averageDomesticPurchasePrice;

    @ApiModelProperty("库存采购数量")
    private Long inventoryTypeNum;

    @ApiModelProperty("库存采购总额")
    private BigDecimal totalInventoryPurchases;

    @ApiModelProperty("库存采购均价")
    private BigDecimal averageInventoryPurchasePrice;

    @ApiModelProperty("其他采购数量")
    private Long otherTypeNum;

    @ApiModelProperty("其他采购总额")
    private BigDecimal totalOtherPurchases;

    @ApiModelProperty("其他采购均价")
    private BigDecimal averageOtherPurchasePrice;

}
