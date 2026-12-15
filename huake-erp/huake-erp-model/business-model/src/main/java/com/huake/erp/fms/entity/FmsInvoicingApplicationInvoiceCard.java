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
@TableName("fms_invoicing_application_invoice_card")
@ApiModel(value = "FmsInvoicingApplicationInvoiceCard对象", description = "开票申请单-开票明细卡片表")
public class FmsInvoicingApplicationInvoiceCard {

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

    @ApiModelProperty(value = "空行数量")
    @TableField("empty_size")
    private Integer emptySize;

    @ApiModelProperty(value = "金额合计")
    @TableField("total_amount")
    private BigDecimal totalAmount;

    @ApiModelProperty(value = "税额合计")
    @TableField("total_tax_amount")
    private BigDecimal totalTaxAmount;

    @ApiModelProperty(value = "价税合计")
    @TableField("total_price_tax_amount")
    private BigDecimal totalPriceTaxAmount;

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
