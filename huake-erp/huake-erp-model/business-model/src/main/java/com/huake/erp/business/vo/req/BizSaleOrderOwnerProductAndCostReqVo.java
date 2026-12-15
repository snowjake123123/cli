package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-08-03
 */
@Getter
@Setter
public class BizSaleOrderOwnerProductAndCostReqVo {

    @ApiModelProperty("销售订单id")
    private Long saleOrderId;

    @ApiModelProperty("销售订单类型")
    private Integer saleOrderType;

    @ApiModelProperty("销售订单提交时汇率")
    private BigDecimal saleOrderSubmitDateRate;

}
