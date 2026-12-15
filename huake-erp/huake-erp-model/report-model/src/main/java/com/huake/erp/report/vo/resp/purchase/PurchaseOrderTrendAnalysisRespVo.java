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
 * 采购订单分析报表数据响应实体类（趋势分析）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-08
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单分析报表数据响应实体类（趋势分析）")
public class PurchaseOrderTrendAnalysisRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 8969089717478987686L;

    @ApiModelProperty("月份")
    private Integer month;

    @ApiModelProperty("内销采购")
    private BigDecimal domesticType;

    @ApiModelProperty("出口采购")
    private BigDecimal exportType;

    @ApiModelProperty("库存采购")
    private BigDecimal inventoryType;

    @ApiModelProperty("其他采购")
    private BigDecimal otherType;

    @ApiModelProperty("内销采购同比")
    private String domesticCompareToYoy;

    @ApiModelProperty("内销采购环比")
    private String domesticCompareToLty;

    @ApiModelProperty("出口采购同比")
    private String exportCompareToYoy;

    @ApiModelProperty("出口采购环比")
    private String exportCompareToLty;

    @ApiModelProperty("库存采购同比")
    private String inventoryCompareToYoy;

    @ApiModelProperty("库存采购环比")
    private String inventoryCompareToLty;

    @ApiModelProperty("其他采购同比")
    private String otherCompareToYoy;

    @ApiModelProperty("其他采购环比")
    private String otherCompareToLty;

}
