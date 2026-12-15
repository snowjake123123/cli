package com.huake.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 主营行业及分类关联表 实体类
 *
 * @author jiangzc
 * @since 2023-02-13
 */
@Getter
@Setter
@ToString
@TableName("pd_industry_category_relation")
@ApiModel(value = "ProductIndustryCategoryRelation", description = "主营行业及分类关联表")
public class ProductIndustryCategoryRelation {

    private static final long serialVersionUID = -4381850058633086884L;
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(name = "行业分类id")
    private Long id;

    /**
     * 主营行业id
     */
    @ApiModelProperty(name = "主营行业id")
    @TableField("industry_id")
    private Long industryId;

    /**
     * 行业分类id
     */
    @ApiModelProperty(name = "行业分类id")
    @TableField("category_id")
    private Long categoryId;


}
