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
@TableName("fms_invoicing_application_relation_order_card")
@ApiModel(value = "FmsInvoicingApplicationRelationOrderCard对象", description = "开票申请单-订单卡片表")
public class FmsInvoicingApplicationRelationOrderCard {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "开票申请单主表ID")
    @TableField("application_id")
    private Long applicationId;

    @ApiModelProperty(value = "源单Id（销售订单主键id）")
    @TableField("source_order_id")
    private Long sourceOrderId;

    @ApiModelProperty(value = "源单编号（销售订单编号）")
    @TableField("source_order_no")
    private String sourceOrderNo;

    @ApiModelProperty(value = "源单类型（出口订单/内销订单）")
    @TableField("source_order_type")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "销售订单版本")
    @TableField("source_order_version")
    private Integer sourceOrderVersion;

    @ApiModelProperty(value = "源制单人id")
    @TableField("source_creator_id")
    private Long sourceCreatorId;

    @ApiModelProperty(value = "源制单人")
    @TableField("source_creator_name")
    private String sourceCreatorName;

    @ApiModelProperty(value = "订单金额")
    @TableField("order_amount")
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "订单币别")
    @TableField("order_currency")
    private String orderCurrency;

    @ApiModelProperty(value = "本位币金额")
    @TableField("base_currency_amount")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty(value = "本位币别")
    @TableField("base_currency")
    private String baseCurrency;

    /**
     * 原交易币别兑当前组织本位币的提交快照，保存六位精度；同币为 1。
     */
    @ApiModelProperty(value = "原币兑组织本位币的提交汇率")
    @TableField("source_submit_date_rate")
    private BigDecimal sourceSubmitDateRate;

    @ApiModelProperty(value = "申请开票金额")
    @TableField("apply_invoice_amount")
    private BigDecimal applyInvoiceAmount;

    @ApiModelProperty(value = "费用并入产品（0-否 1-是）")
    @TableField("fee_merge_product")
    private Integer feeMergeProduct;

    @ApiModelProperty(value = "分摊规则（1-按数量比例 2-按金额比例）")
    @TableField("allocation_rule")
    private Integer allocationRule;

    @ApiModelProperty(value = "逆向标记（0 正常 1 作废 2关闭）")
    @TableField("is_cancel")
    private Integer isCancel;

    @ApiModelProperty(value = "源单是否发生版本变更 0否 1是")
    @TableField("is_source_changed")
    private Integer isSourceChanged;

    @ApiModelProperty(value = "源单是否发生撤回 0否 1是")
    @TableField("is_source_revoke")
    private Integer isSourceRevoke;

    @ApiModelProperty(value = "是否冻结 0否 1是；冻结后该卡片不允许继续开票操作")
    @TableField("is_freeze")
    private Integer isFreeze;

    @ApiModelProperty(value = "冻结次数")
    @TableField("freeze_frequency")
    private Integer freezeFrequency;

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