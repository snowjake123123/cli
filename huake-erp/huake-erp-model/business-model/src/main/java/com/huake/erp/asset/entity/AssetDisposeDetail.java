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
 * 资产处置明细
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("asset_dispose_detail")
@ApiModel(value = "AssetDisposeDetail对象", description = "资产处置明细")
public class AssetDisposeDetail implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键（雪花）
    */
    @ApiModelProperty(value = "主键（雪花）")
    @TableId(value = "dispose_detail_id", type = IdType.ASSIGN_ID)
    private Long disposeDetailId;

    /**
    * asset_dispose_order.dispose_order_id
    */
    @ApiModelProperty(value = "asset_dispose_order.dispose_order_id")
    @TableField("dispose_order_id")
    private Long disposeOrderId;

    /**
    * 资产档案 asset_info.asset_id（可选范围=资产状态在库）
    */
    @ApiModelProperty(value = "资产档案 asset_info.asset_id（可选范围=资产状态在库）")
    @TableField("asset_id")
    private Long assetId;

    /**
    * 资产编号快照
    */
    @ApiModelProperty(value = "资产编号快照")
    @TableField("asset_code")
    private String assetCode;

    /**
    * 资产名称快照（列表按明细逗号聚合展示）
    */
    @ApiModelProperty(value = "资产名称快照（列表按明细逗号聚合展示）")
    @TableField("asset_name")
    private String assetName;

    /**
    * 规格型号快照
    */
    @ApiModelProperty(value = "规格型号快照")
    @TableField("spec_model")
    private String specModel;

    /**
    * 存放地点（档案快照，只读）
    */
    @ApiModelProperty(value = "存放地点（档案快照，只读）")
    @TableField("location")
    private String location;

    /**
    * 原值（档案财务信息快照，只读）
    */
    @ApiModelProperty(value = "原值（档案财务信息快照，只读）")
    @TableField("original_value")
    private BigDecimal originalValue;

    /**
    * 净值（档案财务信息快照，只读；盈亏金额减数）
    */
    @ApiModelProperty(value = "净值（档案财务信息快照，只读；盈亏金额减数）")
    @TableField("net_value")
    private BigDecimal netValue;

    /**
    * 残值（档案财务信息快照，只读）
    */
    @ApiModelProperty(value = "残值（档案财务信息快照，只读）")
    @TableField("residual_value")
    private BigDecimal residualValue;

    /**
    * 处置金额（≥0；无偿处置填0）
    */
    @ApiModelProperty(value = "处置金额（≥0；无偿处置填0）")
    @TableField("dispose_amount")
    private BigDecimal disposeAmount;

    /**
    * 盈亏金额=处置金额-净值（前端计算传入，正数盘盈、负数盘亏）
    */
    @ApiModelProperty(value = "盈亏金额=处置金额-净值（前端计算传入，正数盘盈、负数盘亏）")
    @TableField("profit_loss_amount")
    private BigDecimal profitLossAmount;

    /**
    * 处置方式 1报废 2调拨 3出售 4捐赠 5投资出租 6置换（AssetDisposeMethodEnum）
    */
    @ApiModelProperty(value = "处置方式 1报废 2调拨 3出售 4捐赠 5投资出租 6置换")
    @TableField("dispose_method")
    private Integer disposeMethod;

    /**
    * 处置原因 1长期闲置 2资产老化 3资产报废 4其他（AssetDisposeReasonEnum）
    */
    @ApiModelProperty(value = "处置原因 1长期闲置 2资产老化 3资产报废 4其他")
    @TableField("dispose_reason")
    private Integer disposeReason;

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
