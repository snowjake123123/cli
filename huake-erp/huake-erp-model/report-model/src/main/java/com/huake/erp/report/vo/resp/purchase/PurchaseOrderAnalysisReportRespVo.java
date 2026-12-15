package com.huake.erp.report.vo.resp.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 采购订单分析报表数据响应实体类（上半部分）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-07
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单分析报表数据响应实体类（上半部分）")
public class PurchaseOrderAnalysisReportRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 6761486466117902317L;

    @ApiModelProperty("采购订单分析报表数据响应实体类(订单金额)")
    private PurchaseAnalysisOrderAmountRespVo purchaseAnalysisOrderAmountRespVo;

    @ApiModelProperty("采购订单分析报表数据响应实体类(订单数量)")
    private PurchaseAnalysisOrderQuantityRespVo purchaseAnalysisOrderQuantityRespVo;

}
