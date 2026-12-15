package com.huake.erp.wms.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 出库单产品信息VO
 *
 * @author xiaokang
 * @since 2023-09-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("出库单产品信息VO")
public class WmsOutboundProductMoveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6814323855461119967L;

    // 采购退货-产品信息 start ---------------
    @ApiModelProperty(value = "单据ID")
    private Long billId;
    private Long orderId;
    private Integer orderType;
    private Integer sourceBillType;

    private Date submitDate;
    private Date createTime;

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("产品缩略图")
    private String pdImg;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;
    private String pdEnName;

    @ApiModelProperty("产品中文型号")
    private String pdCnModel;
    private String pdEnModel;

    @ApiModelProperty("产品中文规格")
    private String specsCnName;
    private String specsEnName;

    private BigDecimal orderNum;

    @ApiModelProperty("计量单位名称")
    private String meterUnitName;

    @ApiModelProperty("发货数量")
    private BigDecimal sendNum;

    private BigDecimal packingNum;

    private Long saleOrderId;
    private String saleOrderCode;
    private Integer saleOrderType;
    private Long salePreparedBy;
    private String salePreparedName;
    private Long tenantId;

    @ApiModelProperty("sku主键id")
    private Long outboundDeliveryProductSkuId;

    @ApiModelProperty("skuPdId")
    private Long skuPdId;

    @ApiModelProperty("产品sku编码")
    private String skuPdCode;

    @ApiModelProperty("发货数量")
    private BigDecimal skuSendNum;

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
    private BigDecimal giveawayUnitPrice;

    /**
     * 赠品出库数量
     */
    @ApiModelProperty(value = "赠品出库数量")
    private BigDecimal giveawayOutboundCount;
}
