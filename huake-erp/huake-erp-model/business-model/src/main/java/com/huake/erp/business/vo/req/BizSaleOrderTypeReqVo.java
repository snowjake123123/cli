package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 销售订单获取销售类型服务类
 *
 * @author heyangyang
 * @since 2026-02-03
 */

@Getter
@Setter
public class BizSaleOrderTypeReqVo implements Serializable {

    @ApiModelProperty("订单id")
    private Long orderId;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("单据类型 12 内销订单 13 出口订单")
    private Integer billType;

    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty(value = "订单金额本位币", hidden = true)
    private BigDecimal baseCurrencyOrderAmount;

    @ApiModelProperty("产品信息")
    private List<BizSaleOrderTypeProductReqVo> productList;
}
