package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;

@Data
public
class WmsObdPriceParam {

    @ApiModelProperty(value = "出库单价")
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @ApiModelProperty(value = "销售订单编号")
    private String saleOrderCode;

    @ApiModelProperty(value = "销售订单id")
    private Long orderId;

    @ApiModelProperty(value = "产品id")
    private Long skuPdId;

    public String getKeyBySkuPdOrder() {
        return "" + skuPdId + orderId;
    }
}
