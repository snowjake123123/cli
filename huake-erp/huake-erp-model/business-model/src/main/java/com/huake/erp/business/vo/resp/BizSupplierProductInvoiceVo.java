package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 一货多供迁移数据
 *
 * @author heyangyang
 * @since 2026-04-22
 */

@Getter
@Setter
public class BizSupplierProductInvoiceVo implements Serializable {

    @ApiModelProperty("销售订单Id")
    private Long orderId;

    @ApiModelProperty("产品spuId(原销售订单中无sku信息，需要按照spu信息进行数据匹配)")
    private Long pdId;

    @ApiModelProperty("备货方式")
    private Integer stockUp;

    @ApiModelProperty("订单数量")
    private BigDecimal pdCount;

    @ApiModelProperty("库存数量")
    private BigDecimal lockQuantity;

    @ApiModelProperty("待补充数量")
    private BigDecimal replenishmentQuantity;

}
