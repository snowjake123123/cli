package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-08-06
 */

@Data
@TableName("fms_output_invoice_card")
@ApiModel(value = "FmsOutputInvoiceCard", description = "销项发票‑开票明细卡片表")
public class FmsOutputInvoiceCard implements Serializable {
    @ApiModelProperty(value = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "销项发票主表ID")
    @TableField("output_invoice_id")
    private Long outputInvoiceId;

    @ApiModelProperty(value = "源单卡片表ID")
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
