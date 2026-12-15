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

/**
 * 资产领用明细
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("asset_receive_detail")
@ApiModel(value = "AssetReceiveDetail对象", description = "资产领用明细")
public class AssetReceiveDetail implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键（雪花）
    */
    @ApiModelProperty(value = "主键（雪花）")
    @TableId(value = "receive_detail_id", type = IdType.ASSIGN_ID)
    private Long receiveDetailId;

    /**
    * asset_receive_order.receive_order_id
    */
    @ApiModelProperty(value = "asset_receive_order.receive_order_id")
    @TableField("receive_order_id")
    private Long receiveOrderId;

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
    * 库存数量快照（只读，一物一卡=1）
    */
    @ApiModelProperty(value = "库存数量快照（只读，一物一卡=1）")
    @TableField("stock_qty")
    private Integer stockQty;

    /**
    * 领用数量（只读=1）
    */
    @ApiModelProperty(value = "领用数量（只读=1）")
    @TableField("receive_num")
    private Integer receiveNum;

    /**
    * 累计已归还数量（归还单审核通过按件累加）
    */
    @ApiModelProperty(value = "累计已归还数量（归还单审核通过按件累加）")
    @TableField("returned_num")
    private Integer returnedNum;

    /**
    * 存放地点（档案带出可改；审核通过写入档案存放地点）
    */
    @ApiModelProperty(value = "存放地点（档案带出可改；审核通过写入档案存放地点）")
    @TableField("location")
    private String location;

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
