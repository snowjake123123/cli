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
 * 采购订单分析报表数据响应实体类(订单金额扩展数据实体类)
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-08
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单分析报表数据响应实体类(订单金额扩展数据实体类)")
public class PurchaseAnalysisOrderAmountExtVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -4113050748239096518L;

    @ApiModelProperty("采购类型：0：出口采购 1：内销采购 2：库存采购 3：其他采购")
    private Integer purchaseType;

    @ApiModelProperty("订单金额")
    private BigDecimal orderAmount;

    @ApiModelProperty("金额占比")
    private String amountProportion;

    @ApiModelProperty("订单数量")
    private Integer orderNum;

}
