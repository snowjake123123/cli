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

import java.io.Serial;
import java.io.Serializable;

/**
 * 产品手册和分类关联表
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-23
 */
@Getter
@Setter
@ToString
@ApiModel("产品手册和分类关联表")
@TableName("pd_handbook_category")
public class PdHandbookCategory implements Serializable {
    @Serial
    private static final long serialVersionUID = -4073711833103727922L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @TableField("handbook_id")
    @ApiModelProperty("产品手册id")
    private Long handbookId;

    @TableField("category_id")
    @ApiModelProperty("分类id")
    private Long categoryId;

    @TableField(exist = false)
    @ApiModelProperty("分类名称")
    private String categoryName;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

}
