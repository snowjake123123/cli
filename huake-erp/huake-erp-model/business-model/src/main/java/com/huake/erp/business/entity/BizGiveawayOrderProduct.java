package com.huake.erp.business.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 赠品订单产品信息表(BizGiveawayOrderProduct)实体类
 *
 * @author jiangzc
 * @since 2023-09-18 15:16:37
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "biz_giveaway_order_product")
@ApiModel(value = "BizGiveawayOrderProduct", description = "赠品订单产品信息表-实体类")
public class BizGiveawayOrderProduct implements Serializable {

    @Serial
    private static final long serialVersionUID = -62154157026190602L;
    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;
    /**
     * 赠品订单id
     */
    @ApiModelProperty("赠品订单id")
    private Long orderId;
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long pdId;
    /**
     * 产品编码
     */
    @ApiModelProperty("产品编码")
    private String pdCode;
    /**
     * 缩略图地址
     */
    @ApiModelProperty("缩略图地址")
    @TableField(exist = false)
    private String filePath;
    /**
     * 产品中文名称
     */
    @ApiModelProperty("产品中文名称")
    private String pdCnName;
    /**
     * 产品英文名称
     */
    @ApiModelProperty("产品英文名称")
    private String pdEnName;
    /**
     * 产品中文型号
     */
    @ApiModelProperty("产品中文型号")
    private String pdCnModel;
    /**
     * 产品英文型号
     */
    @ApiModelProperty("产品英文型号")
    private String pdEnModel;
    /**
     * 中文规格
     */
    @ApiModelProperty("中文规格")
    private String specsCnName;
    /**
     * 产品英文规格
     */
    @ApiModelProperty("产品英文规格")
    private String specsEnName;
    /**
     * 单价
     */
    @ApiModelProperty("单价")
    private BigDecimal unitPrice;
    /**
     * 入库数量
     */
    @ApiModelProperty("入库数量")
    private BigDecimal receiptQuantity;
    /**
     * 出库数量
     */
    @ApiModelProperty("出库数量")
    private BigDecimal outboundQuantity;

    /**
     * 计量单位名称
     */
    @ApiModelProperty("计量单位名称")
    private String meterUnitName;
    /**
     * 订单金额
     */
    @ApiModelProperty("订单金额")
    private BigDecimal orderAmount;
    /**
     * 溢短比例
     */
    @ApiModelProperty("溢短比例")
    private Integer overShortRatio;
    /**
     * 可用库存
     */
    @ApiModelProperty("可用库存")
    private BigDecimal availableStock;
    /**
     * 备货方式;0-库存 1-采购 2-生产
     */
    @ApiModelProperty("备货方式;0-库存 1-采购 2-生产")
    private Integer stockUp;
    /**
     * 实发数量
     */
    @ApiModelProperty("实发数量")
    private BigDecimal actualAmount;
    /**
     * 赠品数量
     */
    @ApiModelProperty("赠品数量")
    @NotNull(message = "{NotNull.BizGiveawayOrderProduct.giveawayCount}")
    private BigDecimal giveawayCount;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remark;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
    /**
     * 供货商类型 0 :主供货商 1：相关供应商 2：生产厂家
     */
    @ApiModelProperty("供货商类型 0 :主供货商 1：相关供应商 2:生产厂家")
    private Integer supplierType;
}
