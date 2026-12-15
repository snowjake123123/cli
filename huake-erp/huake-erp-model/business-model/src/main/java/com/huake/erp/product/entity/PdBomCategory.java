package com.huake.erp.product.entity;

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

import java.io.Serializable;

/**
 * bom分类表
 *
 * @author heyangyang
 * @since 2025-06-30
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pd_bom_category")
@ApiModel(value = "PdBomCategory对象", description = "bom分类表")
public class PdBomCategory extends BaseModel implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 分类id
    */
    @ApiModelProperty(value = "分类id")
    @TableId(value = "category_id", type = IdType.ASSIGN_ID)
    private Long categoryId;

    /**
    * 产品分类中文名称
    */
    @ApiModelProperty(value = "产品分类中文名称")
    @TableField("category_name")
    private String categoryName;


    /**
    * 上级分类id
    */
    @ApiModelProperty(value = "上级分类id")
    @TableField("parent_id")
    private Long parentId;

    /**
    * 排序方式
    */
    @ApiModelProperty(value = "排序方式")
    @TableField("sort")
    private Integer sort;

    /**
    * 是否是初始化数据（true-是，false-不是）
    */
    @ApiModelProperty(value = "是否是初始化数据（true-是，false-不是）")
    @TableField("is_init")
    private Boolean init;

    /**
    * 备注
    */
    @ApiModelProperty(value = "备注")
    @TableField("remarks")
    private String remarks;

    /**
    * 组织ID
    */
    @ApiModelProperty(value = "组织ID")
    @TableField("org_id")
    private Long orgId;


}
