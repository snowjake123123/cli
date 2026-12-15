package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 关联订单-出库单
 *
 * @author jiangzc
 * @since 2023-06-19
 */

@Setter
@Getter
@ToString
@ApiModel("关联订单-出库单反参")
public class FmsOutputInvoiceRelationOutboundDelivery {

    @ApiModelProperty("出库单id")
    private Long deliveryId;

    @ApiModelProperty("出库单编号")
    private String deliveryCode;

    @ApiModelProperty("出库金额")
    private BigDecimal deliverAmount;
}
