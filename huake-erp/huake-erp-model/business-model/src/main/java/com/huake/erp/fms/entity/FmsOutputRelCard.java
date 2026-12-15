package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2026-08-06
 */

@Data
@TableName("fms_output_rel_card")
@ApiModel(value = "FmsOutputRelCard", description = "销项发票‑源单卡片表")
public class FmsOutputRelCard implements Serializable {

    @ApiModelProperty(value = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "销项发票主表ID")
    @TableField("output_invoice_id")
    private Long outputInvoiceId;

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
