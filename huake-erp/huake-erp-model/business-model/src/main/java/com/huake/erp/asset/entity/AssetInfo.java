package com.huake.erp.asset.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

/**
 * 资产档案
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("asset_info")
@ApiModel(value = "AssetInfo对象", description = "资产档案")
public class AssetInfo extends BaseModel {

    private static final long serialVersionUID = 1L;

    /**
    * 主键（雪花）
    */
    @ApiModelProperty(value = "主键（雪花）")
    @TableId(value = "asset_id", type = IdType.ASSIGN_ID)
    private Long assetId;

    /**
    * 资产编号 ZCDA-日期-流水（应用层唯一，普通索引）
    */
    @ApiModelProperty(value = "资产编号 ZCDA-日期-流水（应用层唯一，普通索引）")
    @TableField("bill_code")
    private String billCode;

    /**
    * 资产名称
    */
    @ApiModelProperty(value = "资产名称")
    @TableField("asset_name")
    private String assetName;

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
    * 规格型号
    */
    @ApiModelProperty(value = "规格型号")
    @TableField("spec_model")
    private String specModel;

    /**
    * 品牌
    */
    @ApiModelProperty(value = "品牌")
    @TableField("brand")
    private String brand;

    /**
    * 制造厂商
    */
    @ApiModelProperty(value = "制造厂商")
    @TableField("manufacturer")
    private String manufacturer;

    /**
    * 计量单位（名称冗余引用）
    */
    @ApiModelProperty(value = "计量单位（名称冗余引用）")
    @TableField("meter_unit_name")
    private String meterUnitName;

    /**
    * 备注
    */
    @ApiModelProperty(value = "备注")
    @TableField("remark")
    private String remark;

    /**
    * 来源资产采购单 asset_purchase_order.purchase_order_id（采购入库链路带出；手工/导入为空）
    */
    @ApiModelProperty(value = "来源资产采购单 asset_purchase_order.purchase_order_id（采购入库链路带出；手工/导入为空）")
    @TableField("purchase_order_id")
    private Long purchaseOrderId;

    /**
    * 来源资产入库单 asset_entry_order.entry_id（手工/导入为空）
    */
    @ApiModelProperty(value = "来源资产入库单 asset_entry_order.entry_id（手工/导入为空）")
    @TableField("entry_id")
    private Long entryId;

    /**
    * 来源入库明细 asset_entry_detail.entry_detail_id
    */
    @ApiModelProperty(value = "来源入库明细 asset_entry_detail.entry_detail_id")
    @TableField("entry_detail_id")
    private Long entryDetailId;

    /**
    * 库存数量（正整数）
    */
    @ApiModelProperty(value = "库存数量（正整数）")
    @TableField("stock_qty")
    private Integer stockQty;

    /**
    * 组织id
    */
    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;


}
