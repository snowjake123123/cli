package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 文档分类表
 *
 * @author heyangyang
 * @since 2023-06-29
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("co_document_category")
@ApiModel(value = "CoDocumentCategory对象", description = "文档分类表")
public class CoDocumentCategory extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 分类id
     */
    @ApiModelProperty(value = "分类id")
    @TableId(value = "category_id", type = IdType.ASSIGN_ID)
    @NotNull(message = "{NotNull.CoDocumentCategory.categoryId}", groups = {UpdateGroup.class})
    private Long categoryId;

    /**
     * 产品分类中文名称
     */
    @ApiModelProperty(value = "产品分类中文名称")
    @TableField("category_cn_name")
    @NotBlank(message = "{NotBlank.CoDocumentCategory.categoryCnName}")
    private String categoryCnName;

    /**
     * 产品分类英文名称
     */
    @ApiModelProperty(value = "产品分类英文名称")
    @TableField("category_en_name")
    private String categoryEnName;

    /**
     * 上级分类id
     */
    @ApiModelProperty(value = "上级分类id")
    @TableField("parent_id")
    @NotNull(message = "{NotNull.CoDocumentCategory.parentId}")
    private Long parentId;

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

    /**
     * 排序
     */
    @ApiModelProperty(value = "排序")
    @TableField("sort")
    private Integer sort;

    /**
     * 是否是初始化数据(true-是，false-不是)
     */
    @TableField("is_init")
    private Boolean init;


}
