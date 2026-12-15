package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * @author kimi
 * @since 2024-04-13
 **/
@Data
public
class WmsOutboundSaleSupplyInfoVo {
    /**
     * 销售订单id
     */
    @ApiModelProperty("销售订单id")
    private Long saleOrderId;

    @ApiModelProperty("销售订单编号")
    private String saleOrderCode;
    /**
     * 销售订单类型
     */
    @ApiModelProperty("销售订单类型")
    private Integer saleOrderType;
    /**
     * 源制单人名称
     */
    @ApiModelProperty("销售订单制单人")
    private String salePreparedName;

    @ApiModelProperty(value = "产品skuid")
    private Long skuPdId;
    /**
     * 采购、生产订单id
     */
    @ApiModelProperty("采购、生产订单id")
    private Long supplyOrderId;

    @ApiModelProperty("采购、生产订单编号")
    private String supplyOrderCode;
    /**
     * 采购类型、生产
     */
    @ApiModelProperty("采购类型、生产")
    private Integer supplyOrderType;
    private BigDecimal orderCount;
    private BigDecimal outboundCount;
    /**
     * 源制单人名称
     */
    @ApiModelProperty("采购、生产订单制单人")
    private String supplyPreparedName;

    @ApiModelProperty("入库单价")
    private BigDecimal entryUnitPrice;

    @ApiModelProperty("入库成本")
    private BigDecimal entryCost;
    /**
     * 赠品出库数量
     */
    @ApiModelProperty(value = "赠品出库数量")
    private BigDecimal giveawayQuantity;

    private Long entryId;

    @ApiModelProperty("来源数据状态")
    private String sourceDataStatus;

    @ApiModelProperty("合并前标准入库单数量")
    private Integer standardInboundBillCount;

    @ApiModelProperty("合并前系统批次数量")
    private Integer systemBatchCount;

    @ApiModelProperty("入库单价数据是否完整")
    private Boolean entryUnitPriceComplete;

    @ApiModelProperty("入库成本数据是否完整")
    private Boolean entryCostComplete;

    public String getKeyBySkuPdOrder() {
        return "" + skuPdId + saleOrderId;
    }
}
