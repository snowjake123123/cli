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
 * @since 2026-08-10
 */
@Data
@TableName("fms_output_rel_apply")
@ApiModel(value = "FmsOutputInvoiceRelApply", description = "销项发票‑开票申请关联中间表")
public class FmsOutputRelApply implements Serializable {

    @ApiModelProperty(value = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "销项发票主表ID")
    @TableField("output_invoice_id")
    private Long outputInvoiceId;

    @ApiModelProperty(value = "来源开票申请单ID")
    @TableField("invoicing_application_id")
    private Long invoicingApplicationId;

    @ApiModelProperty(value = "开票申请单号")
    @TableField("invoicing_application_no")
    private String invoicingApplicationNo;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;

    @ApiModelProperty(value = "orgId")
    @TableField("org_id")
    private Long orgId;

}
