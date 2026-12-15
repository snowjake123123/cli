package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-06-04
 */

@Getter
@Setter
public class WmsOutboundDeliverySkuSendNumRespVo {

    @ApiModelProperty(value = "出库单产品SKU明细ID")
    private Long outboundDeliveryProductSkuId;

    @ApiModelProperty(value = "发货数量")
    private BigDecimal sendNum;

    @ApiModelProperty(value = "SKU对应的产品ID")
    private Long skuPdId;

}
