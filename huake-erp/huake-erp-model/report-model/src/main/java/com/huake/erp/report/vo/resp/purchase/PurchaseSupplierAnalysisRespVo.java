package com.huake.erp.report.vo.resp.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 供货商分析报表响应实体类（趋势分析）
 *
 * @author rex
 * @version 1.0
 * @since 2025-04-23
 */
@Getter
@Setter
@ToString
@ApiModel("供货商分析报表响应实体类（趋势分析）")
public class PurchaseSupplierAnalysisRespVo extends PurchaseSupplierAnalysisTotalRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2403911971617875685L;

    @ApiModelProperty("年")
    private Integer year;

    @ApiModelProperty("月份")
    private Integer month;

}
