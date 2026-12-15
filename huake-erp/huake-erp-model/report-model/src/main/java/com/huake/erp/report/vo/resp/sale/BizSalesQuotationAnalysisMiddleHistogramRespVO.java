package com.huake.erp.report.vo.resp.sale;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 销售报价分析表-销售报价分析表中部柱状图数据响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-05-09
 */
@Getter
@Setter
@ToString
@ApiModel("销售报价分析表-销售报价分析表中部柱状图数据响应实体类")
public class BizSalesQuotationAnalysisMiddleHistogramRespVO implements Serializable {
    @Serial
    private static final long serialVersionUID = -7427472143097852195L;

    @ApiModelProperty("数据ID,客户则是客户ID，国家则为空")
    private Long id;

    @ApiModelProperty("数据名称,客户则是客户名称，国家则为国家名称")
    private String name;

    @ApiModelProperty("数据值")
    private BigDecimal value;
}
