package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 产品属性单位表
 *
 * @author heyangyang
 * @since 2024-10-28
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("sys_product_attribute_unit")
@ApiModel(value = "SysProductAttributeUnit对象", description = "产品属性单位表")
public class SysProductAttributeUnit implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "产品属性单位id")
    @TableId(value = "attribute_unit_id", type = IdType.ASSIGN_ID)
    private Long attributeUnitId;

    @ApiModelProperty(value = "产品属性id")
    @TableField("attribute_id")
    private Long attributeId;

    @ApiModelProperty(value = "产品属性单位名称")
    @TableField("attribute_unit_name")
    private String attributeUnitName;

    @ApiModelProperty(value = "产品属性英文单位名称")
    @TableField("attribute_unit_en_name")
    private String attributeUnitEnName;

}
