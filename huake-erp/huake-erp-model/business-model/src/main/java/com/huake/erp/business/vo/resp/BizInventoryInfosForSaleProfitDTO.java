package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2024-10-31
 */
@Getter
@Setter
public class BizInventoryInfosForSaleProfitDTO {

    @ApiModelProperty(value = "关系ID")
    private Long relationId;

    @ApiModelProperty(value = "冻结数量")
    private BigDecimal operateCount;

    @ApiModelProperty(value = "单价")
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "销售订单ID")
    private Long orderId;

    @ApiModelProperty(value = "供货订单号")
    private Long supplyOrderId;

    @ApiModelProperty(value = "供货订单号")
    private String supplyOrderCode;

    @ApiModelProperty(value = "供货订单号")
    private Integer supplyOrderType;

    @ApiModelProperty(value = "供货订单创建人")
    private String supplyOrderCreateName;

    @ApiModelProperty(value = "供货金额")
    private BigDecimal supplyAmount;

    @ApiModelProperty(value = "销售对应本位币金额")
    private BigDecimal actualStandardCurrencyAmount;
}
