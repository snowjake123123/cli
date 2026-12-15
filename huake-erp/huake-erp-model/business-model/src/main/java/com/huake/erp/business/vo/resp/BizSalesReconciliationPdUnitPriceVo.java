package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2025-04-21
 */
@Data
@ApiModel(value = "BizSalesReconciliationPdUnitPriceVo", description = "销售订单产品单价")
public class BizSalesReconciliationPdUnitPriceVo implements Serializable {

    @ApiModelProperty("销售订单ID")
    private Long orderId;

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("产品单价")
    private BigDecimal unitPrice;

    @ApiModelProperty("标品数量")
    private BigDecimal count;

    @ApiModelProperty("赠品数量")
    private BigDecimal giveawayCount = BigDecimal.ZERO;
}
