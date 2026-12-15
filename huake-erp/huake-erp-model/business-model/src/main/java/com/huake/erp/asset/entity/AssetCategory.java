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
 * 资产分类
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("asset_category")
@ApiModel(value = "AssetCategory对象", description = "资产分类")
public class AssetCategory extends BaseModel {

    private static final long serialVersionUID = 1L;

    /**
    * 主键（雪花）
    */
    @ApiModelProperty(value = "主键（雪花）")
    @TableId(value = "category_id", type = IdType.ASSIGN_ID)
    private Long categoryId;

    /**
    * 分类编码（编码规则 ZCFL-，租户+组织内唯一）
    */
    @ApiModelProperty(value = "分类编码（编码规则 ZCFL-，租户+组织内唯一）")
    @TableField("bill_code")
    private String billCode;

    /**
    * 分类名称（同级唯一，应用层校验）
    */
    @ApiModelProperty(value = "分类名称（同级唯一，应用层校验）")
    @TableField("category_cn_name")
    private String categoryCnName;

    /**
    * 分类英文名称
    */
    @ApiModelProperty(value = "分类英文名称")
    @TableField("category_en_name")
    private String categoryEnName;

    /**
    * 上级分类 category_id，0=一级；最多三级（同 ProductCategoryService.MAXIMUM_LEVEL）
    */
    @ApiModelProperty(value = "上级分类 category_id，0=一级；最多三级（同 ProductCategoryService.MAXIMUM_LEVEL）")
    @TableField("parent_id")
    private Long parentId;

    /**
    * 同级排序
    */
    @ApiModelProperty(value = "同级排序")
    @TableField("sort")
    private Integer sort;

    /**
    * 是否是初始化数据（true-是，false-不是）
    */
    @ApiModelProperty(value = "是否是初始化数据（true-是，false-不是）")
    @TableField("is_init")
    private Boolean isInit;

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
    * 组织id（不走租户插件，查询手写）
    */
    @ApiModelProperty(value = "组织id（不走租户插件，查询手写）")
    @TableField("org_id")
    private Long orgId;


}
