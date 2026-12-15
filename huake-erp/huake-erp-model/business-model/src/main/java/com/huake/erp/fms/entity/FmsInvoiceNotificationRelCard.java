package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 开票通知单-开票内容块(FmsInvoiceNotificationRelCard)实体类
 * 一个块对应一张源单（如采购订单），同时承载源单快照信息与费用分摊配置
 *
 * @author jiangzc
 * @since 2026-08-30
 */

@Data
@TableName("fms_invoice_notification_rel_card")
@ApiModel(value = "FmsInvoiceNotificationRelCard", description = "开票通知单‑开票内容块")
public class FmsInvoiceNotificationRelCard implements Serializable {

    @ApiModelProperty(value = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "开票通知单主表ID")
    @TableField("invoice_id")
    private Long invoiceId;

    @ApiModelProperty(value = "源单id（关联订单id）")
    @TableField("source_order_id")
    private Long sourceOrderId;

    @ApiModelProperty(value = "源单编号（关联订单编号）")
    @TableField("source_order_code")
    private String sourceOrderCode;

    @ApiModelProperty(value = "源单类型")
    @TableField("source_order_type")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "采购订单类型")
    @TableField("purchase_type_name")
    private String purchaseTypeName;

    @ApiModelProperty(value = "源制单人Id")
    @TableField("source_create_by")
    private Long sourceCreateBy;

    @ApiModelProperty(value = "源制单人")
    @TableField("source_create_name")
    private String sourceCreateName;

    @ApiModelProperty(value = "厂家单号")
    @TableField("manufacturer_num")
    private String manufacturerNum;

    @ApiModelProperty(value = "供货商id")
    @TableField("supplier_id")
    private Long supplierId;

    @ApiModelProperty(value = "供货商编码")
    @TableField("supplier_code")
    private String supplierCode;

    @ApiModelProperty(value = "供货商名称")
    @TableField("supplier_name")
    private String supplierName;

    @ApiModelProperty(value = "订单金额")
    @TableField("total_order_amount")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty(value = "订单本位币金额（采购订单使用）")
    @TableField("total_order_base_currency_amount")
    private BigDecimal totalOrderBaseCurrencyAmount;

    @ApiModelProperty(value = "订单币别")
    @TableField("currency_type")
    private String currencyType;

    @ApiModelProperty(value = "本位币别")
    @TableField("base_currency")
    private String baseCurrency;

    @ApiModelProperty(value = "申请开票金额")
    @TableField(value = "apply_invoice_amount", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal applyInvoiceAmount;

    @ApiModelProperty(value = "报销金额")
    @TableField(value = "reimbursement_amount", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal reimbursementAmount;

    @ApiModelProperty(value = "实付金额")
    @TableField(value = "actual_amount", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal actualAmount;

    @ApiModelProperty(value = "已收票金额")
    @TableField(value = "received_amount", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal receivedAmount;

    @ApiModelProperty(value = "待收票金额")
    @TableField(value = "pending_amount", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal pendingAmount;

    @ApiModelProperty(value = "是否作废/关闭，0正常，1已作废，2关闭")
    @TableField("is_cancel")
    private Integer isCancel = BizOrderIsCancelEnum.NORMAL.getValue();

    @ApiModelProperty(value = "源单是否发生版本变更 0否 1是")
    private Integer isSourceChanged;

    @ApiModelProperty(value = "源单是否发生撤回 0否 1是")
    private Integer isSourceRevoke;

    @ApiModelProperty(value = "费用并入产品（0‑否 1‑是）")
    @TableField("fee_merge_product")
    private Integer feeMergeProduct;

    @ApiModelProperty(value = "分摊规则（1‑按数量比例 2‑按金额比例）")
    @TableField("allocation_rule")
    private Integer allocationRule;

    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;
}
