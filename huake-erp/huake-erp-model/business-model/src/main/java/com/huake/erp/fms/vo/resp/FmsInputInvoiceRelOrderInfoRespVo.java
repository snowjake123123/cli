package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-09-16
 */
@Getter
@Setter
public class FmsInputInvoiceRelOrderInfoRespVo implements Serializable {

    @ApiModelProperty(value = "源单Id（关联订单id）")
    private Long sourceOrderId;

    @ApiModelProperty(value = "源单编号（关联订单编号）")
    private String sourceOrderNo;

    @ApiModelProperty(value = "源单类型（采购订单/物流结算单/付款申请单/费用报销单等）")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "关联订单版本")
    private Integer sourceOrderVersion;

    @ApiModelProperty(value = "关联提交时汇率")
    private BigDecimal submitRate;

    @ApiModelProperty("订单金额")
    private BigDecimal relOrderAmount;

    @ApiModelProperty("订单币别")
    private String relOrderCurrency;

    @ApiModelProperty(value = "订单本位币金额")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty(value = "本位币别")
    private String baseCurrency;
}
