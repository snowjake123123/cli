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
 * 行业分类表 实体类
 *
 * @author jiangzc
 * @since 2023-02-13
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@TableName("pd_industry_category")
@ApiModel(value = "ProductIndustryCategory", description = "行业分类表")
public class ProductIndustryCategory extends BaseModel {
    @Serial
    private static final long serialVersionUID = -4381850058633086884L;

    @TableId(value = "category_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("行业分类id")
    private Long categoryId;

    @ApiModelProperty("分类编码")
    @TableField("category_code")
    private String categoryCode;

    @ApiModelProperty("行业分类中文名称")
    @TableField("category_cn_name")
    private String categoryCnName;

    @ApiModelProperty("行业分类英文名称")
    @TableField("category_en_name")
    private String categoryEnName;

    @ApiModelProperty("上级分类id")
    @TableField("parent_id")
    private Long parentId;

    @ApiModelProperty("是否是初始化数据（true-是，false-不是）")
    @TableField("is_init")
    private Boolean initData;

    @ApiModelProperty("排序字段")
    @TableField("sort")
    private Integer sort;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("组织Id")
    @TableField("org_id")
    private Long orgId;


}
