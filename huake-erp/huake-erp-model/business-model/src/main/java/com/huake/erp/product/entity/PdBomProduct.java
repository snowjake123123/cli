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
 * bom 产品表
 *
 * @author heyangyang
 * @since 2025-06-30
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pd_bom_product")
@ApiModel(value = "PdBomProduct对象", description = "bom 产品表")
public class PdBomProduct implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * bom产品id
    */
    @ApiModelProperty(value = "bom产品id")
    @TableId(value = "product_id", type = IdType.ASSIGN_ID)
    private Long productId;

    /**
    * bom主键id
    */
    @ApiModelProperty(value = "bom主键id")
    @TableField("bom_id")
    private Long bomId;

    /**
    * spu id
    */
    @ApiModelProperty(value = "spu id")
    @TableField("pd_id")
    private Long pdId;

    /**
    * sku id
    */
    @ApiModelProperty(value = "sku id")
    @TableField("sku_pd_id")
    private Long skuPdId;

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
