package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 文档分类关联表
 *
 * @author heyangyang
 * @since 2023-06-29
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("co_document_category_association")
@ApiModel(value = "CoDocumentCategoryAssociation对象", description = "文档分类关联表")
public class CoDocumentCategoryAssociation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 文档id
     */
    @ApiModelProperty(value = "文档id")
    @TableField("document_id")
    private Long documentId;

    /**
     * 分类id
     */
    @ApiModelProperty(value = "分类id")
    @TableField("category_id")
    private Long categoryId;

    /**
     * 租户ID
     */
    @ApiModelProperty(value = "租户ID")
    @TableField("tenant_id")
    private Long tenantId;


}
