package com.huake.erp.product.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * bom 分类关联表
 *
 * @author heyangyang
 * @since 2025-06-30
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pd_bom_category_relation")
@ApiModel(value = "PdBomCategoryRelation对象", description = "bom 分类关联表")
public class PdBomCategoryRelation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * bom分类主键id
    */
    @ApiModelProperty(value = "bom分类主键id")
    @TableId(value = "relation_id", type = IdType.ASSIGN_ID)
    private Long relationId;

    /**
    * bom id
    */
    @ApiModelProperty(value = "bom id")
    @TableField("bom_id")
    private Long bomId;

    /**
    * catetory id
    */
    @ApiModelProperty(value = "catetory id")
    @TableField("category_id")
    private Long categoryId;

    /**
    * 创建者
    */
    @ApiModelProperty(value = "创建者")
    @TableField("create_by")
    private Long createBy;

    /**
    * 创建时间
    */
    @ApiModelProperty(value = "创建时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private Date createTime;


}
