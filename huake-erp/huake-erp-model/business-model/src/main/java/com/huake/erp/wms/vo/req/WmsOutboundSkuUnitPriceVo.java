package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 出库单Sku编辑VO
 *
 * @author xiaokang
 * @since 2023-05-09
 */
@Getter
@Setter
@ToString
@ApiModel(value = "WmsOutboundSkuUnitPriceVo", description = "出库单Sku编辑VO")
public class WmsOutboundSkuUnitPriceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -89325761202738707L;
    /**
     * 出库单id
     */
    @ApiModelProperty(value = "出库单id")
    private Long billId;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    private Long outboundDeliveryProductSkuId;

    /**
     * 出库单产品id
     */
    @ApiModelProperty(value = "出库单产品id")
    private Long outboundDeliveryProductId;

    /**
     * 出库单价
     */
    @ApiModelProperty(value = "出库单价")
    private BigDecimal outboundUnitPrice;

    @ApiModelProperty("出库成本")
    private BigDecimal outboundCost;

    /**
     * 赠品出库单价
     */
    @ApiModelProperty(value = "赠品出库单价")
    private BigDecimal giveawayUnitPrice;

    /**
     * 赠品出库成本
     */
    @ApiModelProperty(value = "赠品出库成本")
    private BigDecimal giveawayOutboundCost;

    private List<WmsOutboundSaleSupplyInfoVo> supplyInfos;
}
