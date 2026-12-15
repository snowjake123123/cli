package com.huake.erp.business.vo.resp.report;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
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
@ApiModel("销售订单利润报表统计")
public class BizSaleProfitStatisticSumResp extends BizSaleProfitStatisticData {

    @ApiModelProperty(value = "产品总额同比数")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal productTotalAmountYear;

    @ApiModelProperty(value = "产品总额环比数")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal productTotalAmountChain;

    @ApiModelProperty(value = "费用总额同比数")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal costTotalAmountYear;

    @ApiModelProperty(value = "费用总额环比数")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal costTotalAmountChain;

    @ApiModelProperty(value = "销售总额同比数")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal salesTotalAmountYear;

    @ApiModelProperty(value = "销售总额环比数")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal salesTotalAmountChain;

    @ApiModelProperty(value = "供货总额同比数")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal supplyTotalAmountYear;

    @ApiModelProperty(value = "供货总额环比数")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal supplyTotalAmountChain;

    @ApiModelProperty(value = "初级毛利润同比数")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal initialGrossProfitYear;

    @ApiModelProperty(value = "初级毛利润环比数")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal initialGrossProfitChain;

    @ApiModelProperty(value = "运输费用同比数")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal transportationCostYear;

    @ApiModelProperty(value = "运输费用环比数")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal transportationCostChain;

    @ApiModelProperty(value = "售后费用同比数")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal afterSalesCostYear;

    @ApiModelProperty(value = "售后费用环比数")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal afterSalesCostChain;

    @ApiModelProperty(value = "毛利润同比数")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal grossProfitYear;

    @ApiModelProperty(value = "毛利润环比数")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal grossProfitChain;

}
