package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSpuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 销售退货单-SPU产品行
 *
 * @author lwk
 * @since 2026-06-10
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "biz_sale_return_product_spu")
@ApiModel(value = "BizSaleReturnProductSpu", description = "销售退货单-SPU产品行")
public class BizSaleReturnProductSpu extends BizCommonSpuSnapshotVo {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long id;

    @TableField("bill_id")
    @ApiModelProperty(value = "销售退货单ID")
    private Long billId;

    @TableField("source_bill_id")
    @ApiModelProperty(value = "源单ID（销售订单ID/售后服务单ID）")
    private Long sourceBillId;

    @TableField("source_bill_type")
    @ApiModelProperty(value = "源单类型 12-内销 13-外销 40-售后服务单")
    private Integer sourceBillType;

    @TableField("source_bill_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty(value = "源单日期")
    private Date sourceBillDate;

    @TableField("order_num")
    @ApiModelProperty(value = "订单数量")
    private BigDecimal orderNum;

    @TableField("giveaway_count")
    @ApiModelProperty(value = "赠品数量")
    private BigDecimal giveawayCount;

    @TableField("sent_count")
    @ApiModelProperty(value = "实发总数（SPU下所有SKU实发数量汇总）")
    private BigDecimal sentCount;

    @TableField("warranty_deadline")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty(value = "质保截止日期")
    private Date warrantyDeadline;

    @TableField("invoice_id")
    @ApiModelProperty(value = "发货单ID")
    private Long invoiceId;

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
