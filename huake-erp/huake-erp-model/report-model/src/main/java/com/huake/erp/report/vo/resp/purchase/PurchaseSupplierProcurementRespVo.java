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
 * 供货商分析报表响应实体类
 *
 * @author rex
 * @version 1.0
 * @since 2025-04-23
 */
@Getter
@Setter
@ToString
@ApiModel("供货商分析报表响应实体类(订单类型明细)")
public class PurchaseSupplierProcurementRespVo extends PurchaseSupplierRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6441206714869659593L;

    @ApiModelProperty("采购产品总数量")
    private BigDecimal purchasePdNum = BigDecimal.ZERO;

    @ApiModelProperty("采购产品总数量占比")
    private BigDecimal pdNumProportion = BigDecimal.ZERO;

    @ApiModelProperty("采购产品总金额")
    private BigDecimal purchasePdAmount = BigDecimal.ZERO;

    @ApiModelProperty("采购产品总金额占比")
    private BigDecimal pdAmountProportion = BigDecimal.ZERO;

    @ApiModelProperty("平均采购单价")
    private BigDecimal averagePurchasePrice = BigDecimal.ZERO;

}
