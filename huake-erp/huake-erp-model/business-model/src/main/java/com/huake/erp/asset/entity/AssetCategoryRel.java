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
 * 资产档案-分类关联
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("asset_category_rel")
@ApiModel(value = "AssetCategoryRel对象", description = "资产档案-分类关联")
public class AssetCategoryRel implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
    * 单据id
    */
    @ApiModelProperty(value = "单据id")
    @TableField("host_id")
    private Long hostId;

    /**
    * 单据类型 1 标准规格物 2 资产档案 3 资产采购明细 4 资产入库明细
    */
    @ApiModelProperty(value = "单据类型 1 标准规格物 2 资产档案 3 资产采购明细 4 资产入库明细")
    @TableField("host_type")
    private Integer hostType;

    /**
    * asset_category.category_id
    */
    @ApiModelProperty(value = "asset_category.category_id")
    @TableField("category_id")
    private Long categoryId;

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
