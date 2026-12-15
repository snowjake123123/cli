package com.huake.erp.report.vo.resp.sale;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 销售报价分析表统计数字响应实体类
 * 包括顶部总计、中部四张横向柱状图
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-05-09
 */
@Getter
@Setter
@ToString
@ApiModel("销售报价分析表统计数字响应实体类")
public class BizSalesQuotationAnalysisStatisticsRespVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 9051620421072910400L;

    @ApiModelProperty("顶部数据统计")
    private BizSalesQuotationAnalysisTopTotalRespVO topTotal;

    @ApiModelProperty("客户报价次数TOP10柱状图数据")
    private List<BizSalesQuotationAnalysisMiddleHistogramRespVO> crmQuotationCount;

    @ApiModelProperty("客户报价总额TOP10柱状图数据")
    private List<BizSalesQuotationAnalysisMiddleHistogramRespVO> crmQuotationTotal;

    @ApiModelProperty("国家报价次数TOP10柱状图数据")
    private List<BizSalesQuotationAnalysisMiddleHistogramRespVO> countryQuotationCount;

    @ApiModelProperty("国家报价总额TOP10柱状图数据")
    private List<BizSalesQuotationAnalysisMiddleHistogramRespVO> countryQuotationTotal;

}
