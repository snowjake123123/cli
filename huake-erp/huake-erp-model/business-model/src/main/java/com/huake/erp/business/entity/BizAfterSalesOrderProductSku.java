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
 * @author jiangzc
 * @since 2026-06-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "biz_after_sales_order_product_sku")
@ApiModel(value = "BizAfterSalesOrderProductSku", description = "售后服务单据-SKU明细行")
public class BizAfterSalesOrderProductSku {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long id;

    @TableField("bill_id")
    @ApiModelProperty(value = "售后单ID")
    private Long billId;

    @TableField("bill_product_spu_id")
    @ApiModelProperty(value = "售后SPU产品行ID")
    private Long billProductSpuId;

    @TableField("sku_snapshot_id")
    @ApiModelProperty(value = "SKU快照ID")
    private Long skuSnapshotId;

    @TableField("sku_pd_id")
    @ApiModelProperty(value = "SKU产品ID（冗余）")
    private Long skuPdId;

    @TableField("out_send_num")
    @ApiModelProperty(value = "出运数量")
    private BigDecimal outSendNum;

    @TableField("wait_receive_amount")
    @ApiModelProperty(value = "待收款金额")
    private BigDecimal waitReceiveAmount;

    @TableField("after_sales_type_id")
    @ApiModelProperty(value = "售后类型ID")
    private Long afterSalesTypeId;

    @TableField("after_sales_type")
    @ApiModelProperty(value = "售后类型名称")
    private String afterSalesType;

    @TableField("after_sales_code")
    @ApiModelProperty(value = "售后类型编码")
    private String afterSalesCode;

    @TableField("after_sales_reason_id")
    @ApiModelProperty(value = "售后原因ID")
    private Long afterSalesReasonId;

    @TableField("after_sales_reason")
    @ApiModelProperty(value = "售后原因")
    private String afterSalesReason;

    @TableField("return_quantity")
    @ApiModelProperty(value = "退货数量")
    private BigDecimal returnQuantity;

    @TableField("reissue_quantity")
    @ApiModelProperty(value = "补发数量")
    private BigDecimal reissueQuantity;

    @TableField("sort")
    @ApiModelProperty(value = "排序")
    private Integer sort;

    @TableField("org_id")
    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    @TableField("tenant_id")
    @ApiModelProperty(value = "租户id")
    private Long tenantId;

}
