package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 出库单产品sku信息
 *
 * @author heyangyang
 * @since 2025-04-10
 */
@Getter
@Setter
@TableName("wms_outbound_delivery_product_sku")
@ApiModel(value = "WmsOutboundDeliveryProductSku对象", description = "出库单产品sku信息")
public class WmsOutboundDeliveryProductSku implements Serializable {


    @Serial
    private static final long serialVersionUID = 5149881689768002822L;
    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "outbound_delivery_product_sku_id", type = IdType.ASSIGN_ID)
    private Long outboundDeliveryProductSkuId;

    /**
     * 出库单产品id
     */
    @ApiModelProperty(value = "出库单产品id")
    @TableField("outbound_delivery_product_id")
    private Long outboundDeliveryProductId;

    /**
     * 发货数量
     */
    @ApiModelProperty(value = "发货数量")
    @TableField(insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER, value = "send_num")
    private BigDecimal sendNum;

    /**
     * 发货标品数量
     */
    @ApiModelProperty(value = "发货标品数量")
    @TableField("normal_quantity")
    private BigDecimal normalQuantity;

    /**
     * 发货赠品数量
     */
    @ApiModelProperty(value = "发货赠品数量")
    @TableField("giveaway_quantity")
    private BigDecimal giveawayQuantity;

    /**
     * 出库单价
     */
    @ApiModelProperty(value = "出库单价")
    @TableField("outbound_unit_price")
    private BigDecimal outboundUnitPrice;

    /**
     * 出库成本
     */
    @ApiModelProperty(value = "出库成本")
    @TableField("outbound_cost")
    private BigDecimal outboundCost;

    /**
     * 先进先出单价
     */
    @ApiModelProperty(value = "先进先出单价")
    @TableField("unit_price_FIFO")
    private BigDecimal unitPriceFIFO;

    /**
     * 移动加权平均单价
     */
    @ApiModelProperty(value = "移动加权平均单价")
    @TableField("unit_price_MWAM")
    private BigDecimal unitPriceMWAM;

    /**
     * 先进先出单价
     */
    @ApiModelProperty(value = "先进先出单价")
    @TableField("cost_FIFO")
    private BigDecimal costFIFO;

    /**
     * 移动加权平均单价
     */
    @ApiModelProperty(value = "移动加权平均单价")
    @TableField("cost_MWAM")
    private BigDecimal costMWAM;

    /**
     * 赠品出库单价
     */
    @ApiModelProperty(value = "赠品出库单价")
    @TableField("giveaway_unit_price")
    private BigDecimal giveawayUnitPrice;
    /**
     * 赠品出库数量。
     *
     * <p>赠品出库改造后表列合并为 giveaway_quantity（发货赠品数量），本字段保留兼容
     * 出库明细等别名查询的承接（BizSaleOrderMapper: giveaway_quantity as giveawayOutboundCount）；
     * 库表无 giveaway_outbound_count 列，必须保持 exist=false，否则 MyBatis-Plus
     * 内置 CRUD 生成的 SQL 会引用不存在的列。</p>
     */
    @ApiModelProperty(value = "赠品出库数量")
    @TableField(exist = false)
    private BigDecimal giveawayOutboundCount;
    /**
     * 出库成本
     */
    @ApiModelProperty(value = "赠品出库成本")
    @TableField("giveaway_outbound_cost")
    private BigDecimal giveawayOutboundCost;

    @TableField("sku_snapshot_id")
    @ApiModelProperty("SKU快照ID")
    private Long skuSnapshotId;

    @TableField(exist = false)
    @ApiModelProperty(value = "SKU产品ID")
    private Long skuPdId;

    @TableField(exist = false)
    @ApiModelProperty(value = "SKU编码")
    private String skuPdCode;

    @ApiModelProperty(value = "供货商ID")
    @TableField(exist = false)
    private Long supplierId;

    @TableField(exist = false)
    @ApiModelProperty(value = "供货商编码")
    private String supplierCode;

    @TableField(exist = false)
    @ApiModelProperty(value = "供货商名称")
    private String supplierName;

    @TableField(exist = false)
    @ApiModelProperty(value = "供货商类型 0 :采购单位 1：生产单位 2:委外单位")
    private Integer supplierType;

    @TableField(exist = false)
    @ApiModelProperty(value = "供货等级")
    private Integer supplyGrade;

    @TableField(exist = false)
    @ApiModelProperty(value = "补充规格")
    private String replenishSpecs;

    @TableField(exist = false)
    @ApiModelProperty(name = "厂家货号")
    private String manufacturerNo;

    @TableField(exist = false)
    @ApiModelProperty(value = "生产周期")
    private String productionCycle;

    @TableField(exist = false)
    @ApiModelProperty(value = "备注")
    private String skuPdRemark;

    /**
     * skuPdId分组，需要根据产品id以及skuPdId进行分组 skuPdId存在重复的
     *
     * @return 分组的数据
     */
    public String groupSkuPdId() {
        return outboundDeliveryProductId + ":" + skuPdId;
    }
}
