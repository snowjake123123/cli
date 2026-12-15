package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 销售订单发送数量
 *
 * @author heyangyang
 * @since 2026-07-01
 */

@Getter
@Setter
public class WmsSentProductInfoRespVo implements Serializable {

    @ApiModelProperty("销售订单id")
    private Long saleId;

    @ApiModelProperty(value = "出运计划单状态")
    private Integer billStatus;

    @ApiModelProperty(value = "sku快照ID")
    private Long skuPdId;

    @ApiModelProperty(value = "备货方式")
    private Integer stockUp;

    @ApiModelProperty(value = "Sku 发货数量")
    private BigDecimal skuPlannedShipmentCount;

    @ApiModelProperty(value = "工厂直发数量")
    private BigDecimal directDeliveryNum;

    @ApiModelProperty(value = "非工厂发货数量")
    private BigDecimal nonDirectDeliveryNum;

    @ApiModelProperty(value = "标品出库数量")
    private BigDecimal normalQuantity;

    @ApiModelProperty(value = "赠品出库数量")
    private BigDecimal giveawayQuantity;
}
