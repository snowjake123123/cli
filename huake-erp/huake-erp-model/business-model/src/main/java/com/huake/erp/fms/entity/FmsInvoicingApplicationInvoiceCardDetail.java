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
@TableName("fms_invoicing_application_invoice_card_detail")
@ApiModel(value = "FmsInvoicingApplicationInvoiceCardDetail对象", description = "开票申请单-订单关联开票明细")
public class FmsInvoicingApplicationInvoiceCardDetail {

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

    @ApiModelProperty(value = "开票明细卡片Id")
    @TableField("invoice_card_id")
    private Long invoiceCardId;

    @ApiModelProperty(value = "开票项目名称")
    @TableField("invoice_item_name")
    private String invoiceItemName;

    @ApiModelProperty(value = "开票单位")
    @TableField("invoice_unit")
    private String invoiceUnit;

    @ApiModelProperty(value = "开票数量")
    @TableField("invoice_count")
    private BigDecimal invoiceCount;

    @ApiModelProperty(value = "开票单价（两位小数）")
    @TableField("invoice_unit_price_point_two")
    private BigDecimal invoiceUnitPricePointTwo;

    @ApiModelProperty(value = "开票单价")
    @TableField("invoice_unit_price")
    private BigDecimal invoiceUnitPrice;

    @ApiModelProperty("单价是否手动修改")
    @TableField("is_manual_price")
    private Integer isManualPrice;

    @ApiModelProperty(value = "税率id")
    @TableField("base_data_id")
    private Long baseDataId;

    @ApiModelProperty(value = "税率")
    @TableField("tax_rate")
    private BigDecimal taxRate;

    @ApiModelProperty(value = "税率名称")
    @TableField("tax_rate_cn_name")
    private String taxRateCnName;

    @ApiModelProperty(value = "税额")
    @TableField("tax_amount")
    private BigDecimal taxAmount;

    @ApiModelProperty(value = "价税合计")
    @TableField("total_price_tax")
    private BigDecimal totalPriceTax;

    @ApiModelProperty(value = "不含税金额")
    @TableField("total_amount")
    private BigDecimal totalAmount;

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