package com.huake.erp.asset.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 资产入库明细
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("asset_entry_detail")
@ApiModel(value = "AssetEntryDetail对象", description = "资产入库明细")
public class AssetEntryDetail implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键（雪花）
    */
    @ApiModelProperty(value = "主键（雪花）")
    @TableId(value = "entry_detail_id", type = IdType.ASSIGN_ID)
    private Long entryDetailId;

    /**
    * asset_entry_order.entry_id
    */
    @ApiModelProperty(value = "asset_entry_order.entry_id")
    @TableField("entry_id")
    private Long entryId;

    /**
    * 来源标准规格物品id（快照另存品名，主数据禁用不影响存量）
    */
    @ApiModelProperty(value = "来源标准规格物品id（快照另存品名，主数据禁用不影响存量）")
    @TableField("standard_item_id")
    private Long standardItemId;

    /**
    * 标准品名（来源标准规格物品的品名快照）
    */
    @ApiModelProperty(value = "标准品名（来源标准规格物品的品名快照）")
    @TableField("spec_name")
    private String specName;

    /**
    * 资产名称
    */
    @ApiModelProperty(value = "资产名称")
    @TableField("asset_name")
    private String assetName;

    /**
    * 规格型号
    */
    @ApiModelProperty(value = "规格型号")
    @TableField("spec_model")
    private String specModel;

    /**
    * 采购数量（正整数，>0）
    */
    @ApiModelProperty(value = "采购数量（正整数，>0）")
    @TableField("purchase_num")
    private Integer purchaseNum;

    /**
    * 入库数量（非负；null 与 0 表示本次未入库；提交后件级 SN 行数与正数量一致）
    */
    @ApiModelProperty(value = "入库数量（非负；null 与 0 表示本次未入库；提交后件级 SN 行数与正数量一致）")
    @TableField("qty")
    private Integer qty;

    /**
    * 计量单位
    */
    @ApiModelProperty(value = "计量单位")
    @TableField("meter_unit_name")
    private String meterUnitName;

    /**
    * 单价（采购单带出可改；建档时同时作为原值默认值）
    */
    @ApiModelProperty(value = "单价（采购单带出可改；建档时同时作为原值默认值）")
    @TableField("price")
    private BigDecimal price;

    /**
    * 入库总金额=qty×price
    */
    @ApiModelProperty(value = "入库总金额=qty×price")
    @TableField("total_amount")
    private BigDecimal totalAmount;

    /**
    * 存放地点（建档时写入档案）
    */
    @ApiModelProperty(value = "存放地点（建档时写入档案）")
    @TableField("location")
    private String location;

    /**
    * 对应采购明细 asset_purchase_detail.purchase_detail_id（采购入库时，回写 entered_num 用）
    */
    @ApiModelProperty(value = "对应采购明细 asset_purchase_detail.purchase_detail_id（采购入库时，回写 entered_num 用）")
    @TableField("purchase_detail_id")
    private Long purchaseDetailId;

    /**
    * 组织id
    */
    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;

    /**
    * 租户id
    */
    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;


}
