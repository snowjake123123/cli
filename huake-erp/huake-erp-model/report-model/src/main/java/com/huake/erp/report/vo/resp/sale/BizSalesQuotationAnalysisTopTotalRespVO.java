package com.huake.erp.report.vo.resp.sale;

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
 * 销售报价分析表-销售报价分析表顶部统计数字响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-05-09
 */
@Getter
@Setter
@ToString
@ApiModel("销售报价分析表-销售报价分析表顶部统计数字响应实体类")
public class BizSalesQuotationAnalysisTopTotalRespVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 345812235618468437L;

    @ApiModelProperty("出口报价总额")
    private BigDecimal exportQuotationTotal;

    @ApiModelProperty("出口报价同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal yoyExportQuotationTotal;

    @ApiModelProperty("出口报价环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal ltyExportQuotationTotal;

    @ApiModelProperty("内销报价总额")
    private BigDecimal domesticQuotationTotal;

    @ApiModelProperty("内销报价同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal domesticQuotationYoy;

    @ApiModelProperty("内销报价环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal domesticQuotationLty;

    @ApiModelProperty("报价转化率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal quotationConversionRate;

    @ApiModelProperty("报价转化率同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal quotationConversionRateYoy;

    @ApiModelProperty("报价转化率环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal quotationConversionRateLty;

    @ApiModelProperty("出口报价数")
    private Integer exportQuotationCount;

    @ApiModelProperty("出口报价数同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal exportQuotationCountYoy;

    @ApiModelProperty("出口报价数环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal exportQuotationCountLty;

    @ApiModelProperty("内销报价数")
    private Integer domesticQuotationCount;

    @ApiModelProperty("内销报价数同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal domesticQuotationCountYoy;

    @ApiModelProperty("内销报价数环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal domesticQuotationCountLty;
}
