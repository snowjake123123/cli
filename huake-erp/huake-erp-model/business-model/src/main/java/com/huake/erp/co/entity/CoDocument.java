package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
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

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;

/**
 * 文档表
 *
 * @author heyangyang
 * @since 2023-06-29
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("co_document")
@ApiModel(value = "CoDocument对象", description = "文档表")
public class CoDocument extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 文档id
     */
    @ApiModelProperty(value = "文档id")
    @TableId(value = "document_id", type = IdType.ASSIGN_ID)
    @NotNull(message = "{NotNull.CoDocument.documentId}", groups = {UpdateGroup.class})
    private Long documentId;

    /**
     * 文档编码
     */
    @ApiModelProperty(value = "文档编码")
    @TableField("code")
    private String code;

    /**
     * 文件名称
     */
    @ApiModelProperty(value = "文件名称")
    @TableField("name")
    @Size(max = 64, message = "{Size.CoDocument.name}")
    private String name;

    /**
     * 文档类型 0 正常文档 1 回收站文档
     */
    @ApiModelProperty(value = "文档类型 0 正常文档 1 回收站文档")
    @TableField("document_type")
    private Integer documentType;

    /**
     * 文件id
     */
    @ApiModelProperty(value = "文件id")
    @TableField(value = "related_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long relatedId;

    /**
     * 组织ID
     */
    @ApiModelProperty(value = "组织ID")
    @TableField("org_id")
    private Long orgId;

}
