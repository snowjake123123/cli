package com.huake.erp.business.vo.resp.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2024-10-30
 */

@Getter
@Setter
@ToString
@ApiModel("销售利润数据明细")
public class BizSaleProfitStatisticData {

    @ApiModelProperty(value = "产品总额")
    private BigDecimal productTotalAmount = BigDecimal.ZERO;

    @ApiModelProperty(value = "费用总额")
    private BigDecimal costTotalAmount = BigDecimal.ZERO;

    @ApiModelProperty(value = "销售总额")
    private BigDecimal salesTotalAmount = BigDecimal.ZERO;

    @ApiModelProperty(value = "供货总额")
    private BigDecimal supplyTotalAmount = BigDecimal.ZERO;

    @ApiModelProperty(value = "初级毛利润")
    private BigDecimal initialGrossProfit = BigDecimal.ZERO;

    @ApiModelProperty(value = "运输费用")
    private BigDecimal transportationCost = BigDecimal.ZERO;

    @ApiModelProperty(value = "售后费用")
    private BigDecimal afterSalesCost = BigDecimal.ZERO;

    @ApiModelProperty(value = "毛利润")
    private BigDecimal grossProfit = BigDecimal.ZERO;

}
