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
 * 资产归还明细
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("asset_return_detail")
@ApiModel(value = "AssetReturnDetail对象", description = "资产归还明细")
public class AssetReturnDetail implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键（雪花）
    */
    @ApiModelProperty(value = "主键（雪花）")
    @TableId(value = "return_detail_id", type = IdType.ASSIGN_ID)
    private Long returnDetailId;

    /**
    * asset_return_order.return_order_id
    */
    @ApiModelProperty(value = "asset_return_order.return_order_id")
    @TableField("return_order_id")
    private Long returnOrderId;

    /**
    * 对应领用明细（关联领用单口径下按 领用单+资产id 匹配回填；未关联领用单时为空）
    */
    @ApiModelProperty(value = "对应领用明细 asset_receive_detail.receive_detail_id（未关联领用单时为空）")
    @TableField("receive_detail_id")
    private Long receiveDetailId;

    /**
    * 资产档案 asset_info.asset_id（可选范围=资产状态在用）
    */
    @ApiModelProperty(value = "资产档案 asset_info.asset_id（可选范围=资产状态在用）")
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
    * 归还数量（只读=1）
    */
    @ApiModelProperty(value = "归还数量（只读=1）")
    @TableField("return_num")
    private Integer returnNum;

    /**
    * 归还位置（档案当前存放地点带出可改；审核通过写入档案存放地点）
    */
    @ApiModelProperty(value = "归还位置（档案当前存放地点带出可改；审核通过写入档案存放地点）")
    @TableField("return_position")
    private String returnPosition;

    /**
    * 验收结果 1正常 2损坏 3丢失（AssetCheckResultEnum；损坏/丢失本期不自动生成单据）
    */
    @ApiModelProperty(value = "验收结果 1正常 2损坏 3丢失")
    @TableField("check_result")
    private Integer checkResult;

    /**
    * 回写标记 0未回写 1已回写（审核通过回调幂等键，防 returned_num 重复累加）
    */
    @ApiModelProperty(value = "回写标记 0未回写 1已回写（审核通过回调幂等键）")
    @TableField("writeback_flag")
    private Integer writebackFlag;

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
