package com.huake.erp.pm.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 订单溯源信息
 *
 * @author heyangyang
 * @since 2025-08-26
 */

@Getter
@Setter
public class PmOutsourcingOutboundMaterialTraceSourceVo implements Serializable {

    @ApiModelProperty("销售订单id")
    private Long saleId;

    @ApiModelProperty("销售订单编号")
    private String saleCode;

    @ApiModelProperty("销售订单类型")
    private Integer saleType;

    @ApiModelProperty("销售订单制单人")
    private String saleCreateName;

    @ApiModelProperty(value = "产品skuid")
    private Long skuPdId;

    @ApiModelProperty("溯源订单id")
    private Long traceOrderId;

    @ApiModelProperty("溯源订单编号")
    private String traceOrderCode;

    @ApiModelProperty("溯源订单类型")
    private Integer traceOrderType;

    @ApiModelProperty("溯源制单人")
    private String tracePreparedName;

    @ApiModelProperty("订单数量")
    private BigDecimal orderCount;

    @ApiModelProperty("出库数量")
    private BigDecimal outboundCount;

    @ApiModelProperty("入库单价")
    private BigDecimal entryUnitPrice;

    @ApiModelProperty("入库成本")
    private BigDecimal entryCost;

    @ApiModelProperty("来源数据状态")
    private String sourceDataStatus;

    @ApiModelProperty("标准入库单数量")
    private Integer standardInboundBillCount;

    @ApiModelProperty("系统批次数量")
    private Integer systemBatchCount;

    @ApiModelProperty("入库单价是否完整")
    private Boolean entryUnitPriceComplete;

    @ApiModelProperty("入库成本是否完整")
    private Boolean entryCostComplete;

}
