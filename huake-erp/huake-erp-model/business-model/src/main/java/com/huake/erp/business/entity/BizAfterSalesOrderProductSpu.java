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
 * @author jiangzc
 * @since 2026-06-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "biz_after_sales_order_product_spu")
@ApiModel(value = "BizAfterSalesOrderProductSpu", description = "售后服务单据-SPU产品行")
public class BizAfterSalesOrderProductSpu extends BizCommonSpuSnapshotVo {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long id;

    @TableField("bill_id")
    @ApiModelProperty(value = "售后单ID")
    private Long billId;

    @TableField("source_bill_id")
    @ApiModelProperty(value = "源单ID")
    private Long sourceBillId;

    @TableField("source_bill_type")
    @ApiModelProperty(value = "源单类型 12-内销 13-外销")
    private Integer sourceBillType;

    @TableField("source_bill_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty(value = "源单日期")
    private Date sourceBillDate;

    @TableField("spu_snapshot_id")
    @ApiModelProperty(value = "SPU快照ID")
    private Long spuSnapshotId;

    @TableField("pd_id")
    @ApiModelProperty(value = "产品SPU的pdId（冗余）")
    private Long pdId;

    @TableField("order_num")
    @ApiModelProperty(value = "订单数量")
    private BigDecimal orderNum;

    @TableField("giveaway_count")
    @ApiModelProperty(value = "赠品数量")
    private BigDecimal giveawayCount;

    @TableField("sent_count")
    @ApiModelProperty(value = "出运总数")
    private BigDecimal sentCount;

    @TableField("warranty_deadline")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty(value = "质保截止日期")
    private Date warrantyDeadline;

    @TableField("source")
    @ApiModelProperty(value = "来源： 1-新增本单产品，2-新增")
    private Integer source;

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
