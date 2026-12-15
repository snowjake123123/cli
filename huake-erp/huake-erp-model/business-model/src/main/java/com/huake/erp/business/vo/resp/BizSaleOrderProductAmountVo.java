package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author lwk
 * @since 2025-05-18
 */
@Getter
@Setter
public class BizSaleOrderProductAmountVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3236256677264654863L;

    @ApiModelProperty(name = "订单id")
    private Long orderId;
    /**
     * 产品id
     */
    @ApiModelProperty(name = "产品id")
    private Long pdId;

    @ApiModelProperty(name = "skuPdId")
    private Long skuPdId;

    @ApiModelProperty(name = "单价")
    private BigDecimal unitPrice;

    @ApiModelProperty(name = "订单金额")
    private BigDecimal orderAmount;

    @ApiModelProperty(name = "剩余产品数量")
    private BigDecimal remindNum;

    @ApiModelProperty(name = "剩余赠品数量")
    private BigDecimal remindGiveawayCount;
}
