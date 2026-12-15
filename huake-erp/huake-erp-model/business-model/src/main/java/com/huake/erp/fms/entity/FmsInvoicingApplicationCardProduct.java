package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.math.BigDecimal;


/**
 * @author jiangzc
 * @since 2026-08-03
 */
@Data
@TableName("fms_invoicing_application_card_product")
@ApiModel(value = "FmsInvoicingApplicationCardProduct对象", description = "开票申请单-订单关联产品表")
public class FmsInvoicingApplicationCardProduct {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "开票申请单主表ID")
    @TableField("application_id")
    private Long applicationId;

    @ApiModelProperty(value = "订单卡片表ID")
    @TableField("order_card_id")
    private Long orderCardId;

    @ApiModelProperty(value = "源单id")
    @TableField("source_order_id")
    private Long sourceOrderId;

    @ApiModelProperty(value = "产品id")
    @TableField("product_id")
    private Long productId;

    @ApiModelProperty(value = "产品编码")
    @TableField("pd_code")
    private String pdCode;

    @ApiModelProperty(value = "产品中文名称")
    @TableField("pd_cn_name")
    private String pdCnName;

    @ApiModelProperty(value = "产品英文名称")
    @TableField("pd_en_name")
    private String pdEnName;

    @ApiModelProperty(value = "产品中文规格")
    @TableField("specs_cn_name")
    private String specsCnName;

    @ApiModelProperty(value = "产品英文规格")
    @TableField("specs_en_name")
    private String specsEnName;

    @ApiModelProperty(value = "产品中文型号")
    @TableField("pd_cn_model")
    private String pdCnModel;

    @ApiModelProperty(value = "产品英文型号")
    @TableField("pd_en_model")
    private String pdEnModel;

    @ApiModelProperty(value = "产品单位名称")
    @TableField("meter_unit_name")
    private String meterUnitName;

    @ApiModelProperty(value = "产品单位符号")
    @TableField("meter_unit_symbol")
    private String meterUnitSymbol;

    @ApiModelProperty(value = "标品数量")
    @TableField("standard_count")
    private BigDecimal standardCount;

    @ApiModelProperty(value = "赠品数量")
    @TableField("giveaway_count")
    private BigDecimal giveawayCount;

    @ApiModelProperty(value = "产品单价")
    @TableField("pd_unit_price")
    private BigDecimal pdUnitPrice;

    @ApiModelProperty(value = "产品本位币单价")
    @TableField("pd_base_currency_unit_amount")
    private BigDecimal pdBaseCurrencyUnitAmount;

    @ApiModelProperty(value = "产品金额")
    @TableField("pd_amount")
    private BigDecimal pdAmount;

    @ApiModelProperty(value = "本位币金额")
    @TableField("pd_base_currency_amount")
    private BigDecimal pdBaseCurrencyAmount;

    @ApiModelProperty(value = "分摊费用金额（费用并入产品时记录）")
    @TableField("allocated_fee")
    private BigDecimal allocatedFee;

    @ApiModelProperty(value = "分摊后总金额（费用并入产品时记录）")
    @TableField("allocated_fee_price_tax")
    private BigDecimal allocatedFeePriceTax;

    @ApiModelProperty(value = "出库数量")
    @TableField("outbound_quantity")
    private BigDecimal outboundQuantity;

    @ApiModelProperty(value = "出库金额")
    @TableField("outbound_amount")
    private BigDecimal outboundAmount;

    @ApiModelProperty(value = "排序")
    @TableField("sort")
    private Integer sort;

    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;
}
