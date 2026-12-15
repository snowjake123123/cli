package com.huake.erp.product.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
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
 * 主营行业表 实体类
 *
 * @author jiangzc
 * @since 2023-02-14
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@TableName("pd_main_industry")
@ApiModel(value = "ProductMainIndustry", description = "主营行业表")
public class ProductMainIndustry extends BaseModel {

    @Serial
    private static final long serialVersionUID = 5293624759765821480L;

    @TableId(value = "industry_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(name = "主营行业id")
    private Long industryId;

    @ApiModelProperty(name = "主营行业编码")
    private String industryCode;

    @ApiModelProperty(name = "主营行业版本号")
    private String industryVersion;

    @ApiModelProperty(name = "行业名称")
    private String name;

    @ApiModelProperty(name = "中文应用方案关联文件id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long cnRelatedId;

    @ApiModelProperty(name = "英文应用方案关联文件id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long enRelatedId;

    @ApiModelProperty(name = "行业简介")
    private String introduction;

    @ApiModelProperty(name = "备注")
    private String remarks;

    @ApiModelProperty(name = "组织Id")
    @TableField("org_id")
    private Long orgId;
    
    @ApiModelProperty(name = "品牌Id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long brandId;

    @ApiModelProperty(name = "是否启用 0启用 1禁用")
    @TableField("enabled_disabled")
    private Integer enabledDisabled;

    @ApiModelProperty(name = "产品Id")
    @TableField(exist = false)
    private Long pdId;
}
