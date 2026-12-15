package com.huake.erp.wms.vo.resp;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.huake.erp.wms.vo.req.WmsOutboundSaleSupplyInfoVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-09-10
 */
@Getter
@Setter
@ToString(callSuper = true)
public class WmsOutboundProductSkuInfoVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 6249664777060690228L;

    @ApiModelProperty("拣配skuid")
    private Long packingProductSkuId;
    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "outbound_delivery_product_sku_id", type = IdType.ASSIGN_ID)
    private Long outboundDeliveryProductSkuId;

    @ApiModelProperty("skuPdId")
    private Long skuPdId;

    @ApiModelProperty("产品sku编码")
    private String skuPdCode;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    @ApiModelProperty("产品中文型号")
    private String pdCnModel;

    @ApiModelProperty("产品中文规格")
    private String specsCnName;

    @ApiModelProperty("计量单位名称")
    private String meterUnitName;

    @ApiModelProperty("包裹编号")
    private String parcelCode;

    @ApiModelProperty("发货数量")
    private BigDecimal sendNum;

    @ApiModelProperty(value = "发货标品数量")
    private BigDecimal normalQuantity;

    @ApiModelProperty("合格数量")
    private BigDecimal qualifiedNum;

    @ApiModelProperty("包装数量")
    private BigDecimal packingNum;

    @ApiModelProperty(value = "产品sku补充规格")
    private String replenishSpecs;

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

    /**
     * 赠品出库单价
     */
    @ApiModelProperty(value = "赠品出库单价")
    @TableField("giveaway_unit_price")
    private BigDecimal giveawayUnitPrice;
    /**
     * 赠品出库数量
     */
    @ApiModelProperty(value = "赠品出库数量")
    private BigDecimal giveawayQuantity;
    /**
     * 赠品出库成本
     */
    @ApiModelProperty(value = "赠品出库成本")
    @TableField("giveaway_outbound_cost")
    private BigDecimal giveawayOutboundCost;

    @ApiModelProperty("总成本")
    private BigDecimal totalCost;

    @ApiModelProperty("销售单价")
    private BigDecimal saleUnitPrice;

    @ApiModelProperty("销售金额")
    private BigDecimal saleAmount;

    @ApiModelProperty("销售、采购、生产订单信息")
    private List<WmsOutboundSaleSupplyInfoVo> supplyInfos;

    @ApiModelProperty("库存来源追溯状态：NORMAL、EMPTY、QUERY_FAILED、DATA_INCOMPLETE")
    private String sourceTraceStatus;

    @ApiModelProperty("库存来源追溯提示")
    private String sourceTraceMessage;
}
