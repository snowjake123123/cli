package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2025-04-22
 */
@Data
@ApiModel
public class BizSalesDirectDeliverySummary {

    @ApiModelProperty("销售订单id")
    private Long saleOrderId;

    @ApiModelProperty("销售订单编码")
    private String saleOrderCode;

    @ApiModelProperty("销售订单类型")
    private Integer saleOrderType;

    @ApiModelProperty("出库销售金额")
    private BigDecimal totalPriceSum;
}
