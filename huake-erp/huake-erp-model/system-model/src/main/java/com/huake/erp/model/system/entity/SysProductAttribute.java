package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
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
 * 产品属性表(SysProductAttribute)实体类
 *
 * @author kimi
 * @since 2022-12-22
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_product_attribute")
@ApiModel(value = "SysProductAttribute", description = "产品属性表-实体类")
public class SysProductAttribute extends BaseModel {
    @Serial
    private static final long serialVersionUID = -80247978672287026L;
    /**
     * 产品属性id
     */
    @ApiModelProperty("产品属性id")
    @TableId(value = "attribute_id", type = IdType.ASSIGN_ID)
    private Long attributeId;
    /**
     * 产品属性编码
     */
    @ApiModelProperty("产品属性编码")
    private String attributeCode;
    /**
     * 产品名称id
     */
    @ApiModelProperty("产品名称id")
    private Long productNameId;
    /**
     * 产品型号
     */
    @ApiModelProperty("产品型号")
    private String productModel;
    /**
     * 产品属性名
     */
    @ApiModelProperty("产品中文规格")
    private String attributeName;
    /**
     * 产品属性英文名
     */
    @ApiModelProperty("产品英文规格")
    private String attributeNameEn;
    /**
     * 启用禁用标志 0启用1禁用
     */
    @ApiModelProperty("启用禁用标志 0启用1禁用")
    private Integer attributeStatus;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;

//    @ApiModelProperty("单位是否必填(添加产品时选项)")
//    @TableField("is_unit_required")
//    private Boolean unitRequired;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

}

