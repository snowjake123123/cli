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
 * 资产采购明细
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("asset_purchase_detail")
@ApiModel(value = "AssetPurchaseDetail对象", description = "资产采购明细")
public class AssetPurchaseDetail implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键（雪花）
    */
    @ApiModelProperty(value = "主键（雪花）")
    @TableId(value = "purchase_detail_id", type = IdType.ASSIGN_ID)
    private Long purchaseDetailId;

    /**
    * asset_purchase_order.purchase_order_id
    */
    @ApiModelProperty(value = "asset_purchase_order.purchase_order_id")
    @TableField("purchase_order_id")
    private Long purchaseOrderId;

    /**
    * 标准规格物品id（选中后其全部分类/名称/型号/单位带出）
    */
    @ApiModelProperty(value = "标准规格物品id（选中后其全部分类/名称/型号/单位带出）")
    @TableField("standard_item_id")
    private Long standardItemId;

    /**
    * 资产名称
    */
    @ApiModelProperty(value = "资产名称")
    @TableField("asset_name")
    private String assetName;

    /**
    * 标准品名（来源标准规格物品的品名快照）
    */
    @ApiModelProperty(value = "标准品名（来源标准规格物品的品名快照）")
    @TableField("spec_name")
    private String specName;

    /**
    * 资产规格
    */
    @ApiModelProperty(value = "资产规格")
    @TableField("spec_model")
    private String specModel;

    /**
    * 采购数量（正整数，>0）
    */
    @ApiModelProperty(value = "采购数量（正整数，>0）")
    @TableField("purchase_num")
    private Integer purchaseNum;

    /**
    * 累计已入库数量（入库审核逐行回写 +=，参考 BizPurchaseOrderProduct.actualInStorage；入库状态回写与超量校验依据）
    */
    @ApiModelProperty(value = "累计已入库数量（入库审核逐行回写 +=，参考 BizPurchaseOrderProduct.actualInStorage；入库状态回写与超量校验依据）")
    @TableField("entered_num")
    private Integer enteredNum;

    /**
    * 计量单位
    */
    @ApiModelProperty(value = "计量单位")
    @TableField("meter_unit_name")
    private String meterUnitName;

    /**
    * 采购单价
    */
    @ApiModelProperty(value = "采购单价")
    @TableField("purchase_price")
    private BigDecimal purchasePrice;

    /**
    * 采购金额=数量×单价
    */
    @ApiModelProperty(value = "采购金额=数量×单价")
    @TableField("purchase_amount")
    private BigDecimal purchaseAmount;

    /**
    * 备注
    */
    @ApiModelProperty(value = "备注")
    @TableField("remark")
    private String remark;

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
