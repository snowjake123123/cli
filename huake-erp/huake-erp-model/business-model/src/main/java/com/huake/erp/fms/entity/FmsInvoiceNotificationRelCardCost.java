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
 * 开票通知单-卡片费用表(FmsInvoiceNotificationRelCardCost)实体类
 *
 * @author jiangzc
 * @since 2026-08-30
 */
@Data
@TableName("fms_invoice_notification_rel_card_cost")
@ApiModel(value = "FmsInvoiceNotificationRelCardCost", description = "开票通知单‑卡片费用表")
public class FmsInvoiceNotificationRelCardCost implements Serializable {


    @ApiModelProperty(value = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "开票通知单主表ID")
    @TableField("invoice_id")
    private Long invoiceId;

    @ApiModelProperty(value = "源单卡片表ID")
    @TableField("order_card_id")
    private Long orderCardId;

    @ApiModelProperty(value = "源单id")
    @TableField("source_order_id")
    private Long sourceOrderId;

    @ApiModelProperty(value = "费用id")
    @TableField("cost_id")
    private Long costId;

    @ApiModelProperty(value = "费用名称")
    @TableField("cost_name")
    private String costName;

    @ApiModelProperty(value = "费用英文名称")
    @TableField("cost_en_name")
    private String costEnName;

    @ApiModelProperty(value = "费用金额")
    @TableField("cost_amount")
    private BigDecimal costAmount;

    @ApiModelProperty(value = "币种id")
    @TableField("currency_id")
    private Long currencyId;

    @ApiModelProperty(value = "币种名称")
    @TableField("currency_name")
    private String currencyName;

    @ApiModelProperty(value = "费用本位币金额")
    @TableField("cost_base_currency_amount")
    private BigDecimal costBaseCurrencyAmount;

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
