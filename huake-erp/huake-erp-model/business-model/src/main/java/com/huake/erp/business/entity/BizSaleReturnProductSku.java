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

import java.math.BigDecimal;

/**
 * 销售退货单-SKU明细行
 *
 * @author lwk
 * @since 2026-06-10
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "biz_sale_return_product_sku")
@ApiModel(value = "BizSaleReturnProductSku", description = "销售退货单-SKU明细行")
public class BizSaleReturnProductSku {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long id;

    @TableField("bill_id")
    @ApiModelProperty(value = "销售退货单ID")
    private Long billId;

    @TableField("bill_product_spu_id")
    @ApiModelProperty(value = "销售退货SPU产品行ID")
    private Long billProductSpuId;

    @TableField("sku_snapshot_id")
    @ApiModelProperty(value = "SKU快照ID")
    private Long skuSnapshotId;

    @TableField("invoice_id")
    @ApiModelProperty(value = "发货单ID")
    private Long invoiceId;

    @TableField("out_send_num")
    @ApiModelProperty(value = "实发数量（当前销售订单下该SKU的出运数量合计）")
    private BigDecimal outSendNum;

    @TableField("returns_count")
    @ApiModelProperty(value = "退货数量")
    private BigDecimal returnsCount = BigDecimal.ZERO;

    @TableField("returned_count")
    @ApiModelProperty(value = "已退货数量")
    private BigDecimal returnedCount;

    @TableField("after_sales_type_id")
    @ApiModelProperty(value = "售后服务类型ID")
    private Long afterSalesTypeId;

    @TableField("after_sales_type")
    @ApiModelProperty(value = "售后服务类型名")
    private String afterSalesType;

    @TableField("after_sales_reason_id")
    @ApiModelProperty(value = "售后原因ID")
    private Long afterSalesReasonId;

    @TableField("after_sales_reason")
    @ApiModelProperty(value = "售后原因名")
    private String afterSalesReason;

    @TableField("giveaway_count")
    @ApiModelProperty(value = "赠品数量")
    private BigDecimal giveawayCount;

    @TableField("return_reason_id")
    @ApiModelProperty(value = "退货原因ID（必填）")
    private Long returnReasonId;

    @TableField("return_reason")
    @ApiModelProperty(value = "退货原因（必填）")
    private String returnReason;

    @TableField("remark")
    @ApiModelProperty(value = "备注（非必填）")
    private String remark;

    @TableField("sort")
    @ApiModelProperty(value = "排序")
    private Integer sort;

    @TableField("org_id")
    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    @TableField("tenant_id")
    @ApiModelProperty(value = "租户ID")
    private Long tenantId;
}
