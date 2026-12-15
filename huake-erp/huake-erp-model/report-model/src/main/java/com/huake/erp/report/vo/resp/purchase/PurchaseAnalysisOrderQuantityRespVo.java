package com.huake.erp.report.vo.resp.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 采购订单分析报表数据响应实体类(订单数量)
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-08
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单分析报表数据响应实体类(订单数量)")
public class PurchaseAnalysisOrderQuantityRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 2870250561893057345L;

    @ApiModelProperty("内销采购数量")
    private Integer  domesticTypeNum;

    @ApiModelProperty("出口采购数量")
    private Integer  exportTypeNum;

    @ApiModelProperty("库存采购数量")
    private Integer  inventoryTypeNum;

    @ApiModelProperty("其他采购数量")
    private Integer  otherTypeNum;

    @ApiModelProperty("采购订单总数")
    private Integer totalPurchaseOrder;

    @ApiModelProperty("同比")
    private String compareToYoy;

    @ApiModelProperty("环比")
    private String compareToLty;

}
