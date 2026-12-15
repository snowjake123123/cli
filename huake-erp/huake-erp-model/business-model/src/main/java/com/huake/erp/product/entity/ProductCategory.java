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
import lombok.ToString;

import java.io.Serial;

/**
 * 产品分类表  实体类
 *
 * @author jiangzc
 * @since 2023-02-03
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@TableName("pd_category")
@ApiModel(value = "ProductCategory", description = "产品分类表")
public class ProductCategory extends BaseModel {
    @Serial
    private static final long serialVersionUID = 7779715589274647788L;

    @TableId(value = "category_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("分类id")
    private Long categoryId;

    @ApiModelProperty("分类编码")
    private String categoryCode;

    @ApiModelProperty("产品分类中文名称")
    @TableField("category_cn_name")
    private String categoryCnName;

    @ApiModelProperty("产品分类英文名称")
    @TableField("category_en_name")
    private String categoryEnName;

    @ApiModelProperty("上级分类id")
    @TableField("parent_id")
    private Long parentId;

    @ApiModelProperty("是否是初始化数据（true-是，false-不是）")
    @TableField("is_init")
    private Boolean initData;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("组织Id")
    @TableField("org_id")
    private Long orgId;

    @ApiModelProperty("排序")
    @TableField("sort")
    private Integer sort;

}
