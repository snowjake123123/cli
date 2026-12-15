package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2024-09-10
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "wms_packing_product_sku")
public class WmsPackingProductSkuInfo implements Serializable {
    @Serial
    private static final long serialVersionUID = 6249664777060690228L;

    @ApiModelProperty("主键id")
    @TableId(value = "packing_product_sku_id", type = IdType.ASSIGN_ID)
    private Long packingProductSkuId;

    @ApiModelProperty("拣配包装单产品id")
    private Long packingProductId;

    @ApiModelProperty("sku快照ID")
    private Long skuSnapshotId;

    @ApiModelProperty("skuPdId")
    @TableField(exist = false)
    private Long skuPdId;

    @ApiModelProperty("产品sku编码")
    @TableField(exist = false)
    private String skuPdCode;

    @ApiModelProperty(value = "产品sku补充规格")
    @TableField(exist = false)
    private String replenishSpecs;

    @ApiModelProperty("发货数量")
    private BigDecimal sendNum;

    @ApiModelProperty("工厂直发数量")
    private BigDecimal directDeliveryNum;

    @ApiModelProperty("非工厂直发数量")
    private BigDecimal nonDirectDeliveryNum;

    @ApiModelProperty("标品数量")
    private BigDecimal normalQuantity;

    @ApiModelProperty("赠品数量")
    private BigDecimal giveawayQuantity;

    @ApiModelProperty("出库单价")
    private BigDecimal outboundUnitPrice;

    @ApiModelProperty("出库成本")
    private BigDecimal outboundCost;

    @ApiModelProperty("先进先出单价")
    @TableField(value = "unit_price_FIFO")
    private BigDecimal unitPriceFIFO;

    @ApiModelProperty("先进先出成本")
    @TableField(value = "cost_FIFO")
    private BigDecimal costFIFO;

    @ApiModelProperty("移动加权平均单价")
    @TableField(value = "unit_price_MWAM")
    private BigDecimal unitPriceMWAM;

    @ApiModelProperty("移动加权平均成本")
    @TableField(value = "cost_MWAM")
    private BigDecimal costMWAM;
}
