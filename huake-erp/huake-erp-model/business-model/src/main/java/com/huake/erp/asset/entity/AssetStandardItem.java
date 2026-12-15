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
 * 资产标准规格物品
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("asset_standard_item")
@ApiModel(value = "AssetStandardItem对象", description = "资产标准规格物品")
public class AssetStandardItem extends BaseModel {

    private static final long serialVersionUID = 1L;

    /**
    * 主键（雪花）
    */
    @ApiModelProperty(value = "主键（雪花）")
    @TableId(value = "standard_item_id", type = IdType.ASSIGN_ID)
    private Long standardItemId;

    /**
    * 规格编号 BZGG-xxx（自动生成）
    */
    @ApiModelProperty(value = "规格编号 BZGG-xxx（自动生成）")
    @TableField("bill_code")
    private String billCode;

    /**
    * 标准品名
    */
    @ApiModelProperty(value = "标准品名")
    @TableField("spec_name")
    private String specName;

    /**
    * 规格型号
    */
    @ApiModelProperty(value = "规格型号")
    @TableField("spec_model")
    private String specModel;

    /**
    * 计量单位（按名称冗余引用，同产品档案做法）
    */
    @ApiModelProperty(value = "计量单位（按名称冗余引用，同产品档案做法）")
    @TableField("meter_unit_name")
    private String meterUnitName;

    /**
    * 状态 0启用 1停用
    */
    @ApiModelProperty(value = "状态 0启用 1停用")
    @TableField("status")
    private Integer status;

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


}
