package com.huake.erp.product.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author huixiao.song
 * @date 2024-10-14
 * @desc
 */
@Data
@ApiModel("产品销量分析报表统计数据对象")
public class ProductSalesAnalysisStatisticsRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2729899957906011830L;

    @ApiModelProperty("销售总数")
    private BigDecimal totalNumberOfSales;

    @ApiModelProperty("销售总数同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalNumberOfSalesYoY;

    @ApiModelProperty("销售总数环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalNumberOfSalesMoM;

    @ApiModelProperty("销售客户总数")
    private Integer totalNumberOfCustomer;

    @ApiModelProperty("销售客户总数同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalNumberOfCustomerYoY;

    @ApiModelProperty("销售客户总数环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalNumberOfCustomerMoM;

    @ApiModelProperty("品牌总数")
    private Integer totalNumberOfBrand;

    @ApiModelProperty("品牌总数同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalNumberOfBrandYoY;

    @ApiModelProperty("品牌总数环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalNumberOfBrandMoM;

    @ApiModelProperty("客单价")
    private BigDecimal averageCustomerPrice;

    @ApiModelProperty("客单价同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal averageCustomerPriceYoY;

    @ApiModelProperty("客单价环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal averageCustomerPriceMoM;

    @ApiModelProperty("复购率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal repeatPurchaseRate;

    @ApiModelProperty("复购率同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal repeatPurchaseRateYoY;

    @ApiModelProperty("复购率环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal repeatPurchaseRateMoM;

    @ApiModelProperty("报价转换率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal quoteConversionRate;

    @ApiModelProperty("报价转换率同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal quoteConversionRateYoY;

    @ApiModelProperty("报价转换率环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal quoteConversionRateMoM;
    //销售总额、报价次数合计合计、报价数量合计、报价金额合计（包含同比环比）
    @ApiModelProperty("销售总额")
    private BigDecimal totalSalesAmount;
    
    @ApiModelProperty("销售总额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalSalesAmountYoY;
    
    @ApiModelProperty("销售总额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalSalesAmountMoM;
    
    @ApiModelProperty("报价次数合计")
    private Integer totalQuoteCount;
    
    @ApiModelProperty("报价次数合计同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalQuoteCountYoY;
    
    @ApiModelProperty("报价次数合计环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalQuoteCountMoM;
    
    @ApiModelProperty("报价数量合计")
    private BigDecimal totalQuoteQuantity;
    
    @ApiModelProperty("报价数量合计同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalQuoteQuantityYoY;
    
    @ApiModelProperty("报价数量合计环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalQuoteQuantityMoM;
    
    @ApiModelProperty("报价金额合计")
    private BigDecimal totalQuoteAmount;
    
    @ApiModelProperty("报价金额合计同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalQuoteAmountYoY;
    
    @ApiModelProperty("报价金额合计环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalQuoteAmountMoM;
}
