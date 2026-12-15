package com.huake.erp.model.system.entity;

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
 * 产品属性规格参数枚举表
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-10-11
 */
@Getter
@Setter
@ToString
@TableName("sys_product_attribute_param")
@ApiModel("产品属性规格参数枚举表")
public class SysProductAttributeParam implements Serializable {
    @Serial
    private static final long serialVersionUID = 6996698442739630226L;

    @ApiModelProperty("主键ID")
    @TableId(value = "attribute_param_id", type = IdType.ASSIGN_ID)
    private Long attributeParamId;

    @ApiModelProperty("产品属性id")
    @TableField("attribute_id")
    private Long attributeId;

    @ApiModelProperty("产品属性参数名称")
    @TableField("attribute_param_name")
    private String attributeParamName;

    @ApiModelProperty("产品属性英文参数名称")
    @TableField("attribute_param_en_name")
    private String attributeParamEnName;

    @ApiModelProperty("备注")
    @TableField("remark")
    private String remark;

}
